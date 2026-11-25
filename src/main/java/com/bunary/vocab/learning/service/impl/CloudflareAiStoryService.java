package com.bunary.vocab.learning.service.impl;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bunary.vocab.ai.service.impl.LlmClientService;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO.SceneDTO;
import com.bunary.vocab.service.CloudinaryService.CloudinaryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudflareAiStoryService {

    private final ObjectMapper objectMapper;
    private final CloudinaryService cloudinaryService;
    private final LlmClientService llmClientService;

    @Value("${cloudflare.ai.account-id:1b984f3312d60799a6c4bd9011618140}")
    private String accountId;

    @Value("${cloudflare.ai.api-token:}")
    private String apiToken;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    public static final String DEFAULT_STYLE = "Clean 2D cel-shaded anime digital illustration, vibrant colors, bold outlines, high contrast, simple clean background";

    public static final String DEFAULT_CHARACTER = "a young male explorer with brown hair, tan adventurer hat, and khaki jacket";

    /**
     * Dữ liệu kịch bản 9 cảnh sinh bởi @cf/moonshotai/kimi-k2.7-code
     */
    public record GeneratedScript(
            String title,
            String character,
            String storyEn,
            String storyVi,
            List<SceneDTO> scenes) {
    }

    /**
     * Dùng LlmClientService dùng chung (Gemini -> Fallback Groq) để tự động viết cốt truyện 9 cảnh từ danh sách từ vựng.
     */
    public GeneratedScript generateStoryScript(List<String> terms, String style, String customCharacter) {
        String wordsCsv = String.join(", ", terms);
        String activeStyle = (style != null && !style.isBlank()) ? style : DEFAULT_STYLE;

        String systemPrompt = "You are a creative bilingual English-learning comic writer. Output ONLY a valid JSON object.";
        String userPrompt = """
                Given the following English vocabulary words from a study set: [%s]
                Art style context: %s

                Automatically create a cohesive, memorable 9-scene visual story that naturally incorporates these vocabulary words.
                First, invent one consistent main character visual description (in English, 12-18 words) that fits the theme of the vocabulary words.

                Respond with ONLY a valid JSON object matching this exact schema:
                {
                  "title": "Short catchy English title",
                  "character": "Visual appearance of the consistent main character in English",
                  "storyEn": "Full cohesive English story combining all 9 scenes",
                  "storyVi": "Natural Vietnamese translation of the full story",
                  "scenes": [
                    {
                      "prompt": "Concise visual scene description in English for FLUX.2 image generator (mentioning the character and visual objects)",
                      "caption": "1-2 English sentences for this scene containing some target vocabulary words",
                      "captionVi": "Vietnamese translation of this scene's caption"
                    }
                  ]
                }
                CRITICAL: The "scenes" array MUST contain EXACTLY 9 objects.
                """.formatted(wordsCsv, activeStyle);

        String cleanedJson = llmClientService.generateJson(systemPrompt, userPrompt, 0.7, 2500);

        try {
            JsonNode scriptNode = objectMapper.readTree(cleanedJson);

            String title = scriptNode.path("title").asText("AI Vocabulary Story");
            String character = scriptNode.path("character").asText(DEFAULT_CHARACTER);
            String storyEn = scriptNode.path("storyEn").asText("");
            String storyVi = scriptNode.path("storyVi").asText("");

            List<SceneDTO> scenes = new ArrayList<>();
            JsonNode scenesNode = scriptNode.path("scenes");
            if (scenesNode.isArray()) {
                for (JsonNode s : scenesNode) {
                    if (scenes.size() >= 9)
                        break;
                    scenes.add(SceneDTO.builder()
                            .prompt(s.path("prompt").asText(""))
                            .caption(s.path("caption").asText(""))
                            .captionVi(s.path("captionVi").asText(""))
                            .build());
                }
            }

            while (scenes.size() < 9) {
                int idx = scenes.size() + 1;
                scenes.add(SceneDTO.builder()
                        .prompt("Protagonist continuing the adventure related to " + wordsCsv)
                        .caption("Scene " + idx + " of the vocabulary journey.")
                        .captionVi("Cảnh " + idx + " của hành trình khám phá từ vựng.")
                        .build());
            }

            if (storyEn.isBlank()) {
                storyEn = String.join(" ", scenes.stream().map(SceneDTO::getCaption).toList());
            }
            if (storyVi.isBlank()) {
                storyVi = String.join(" ", scenes.stream().map(SceneDTO::getCaptionVi).toList());
            }

            return new GeneratedScript(title, character, storyEn, storyVi, scenes);
        } catch (Exception e) {
            log.error("Failed to parse story script JSON: {}", e.getMessage(), e);
            throw new RuntimeException("Không thể xử lý dữ liệu truyện từ AI: " + e.getMessage(), e);
        }
    }

    /**
     * Gọi Cloudflare Workers AI (@cf/black-forest-labs/flux-2-klein-4b)
     * Sử dụng ảnh mồi lưới 3x3 kích thước 384x288 để sinh 1 ảnh lớn chứa 9 cảnh con
     * tiết kiệm neuron
     */
    public String generateGridImage(String wordsCsv, String style, String character, List<SceneDTO> scenes) {
        ensureTokenConfigured();

        String activeStyle = (style != null && !style.isBlank()) ? style.trim() : DEFAULT_STYLE;
        String activeChar = (character != null && !character.isBlank()) ? character.trim() : DEFAULT_CHARACTER;

        String[] positions = {
                "Box 1 (top-left)", "Box 2 (top-center)", "Box 3 (top-right)",
                "Box 4 (middle-left)", "Box 5 (center)", "Box 6 (middle-right)",
                "Box 7 (bottom-left)", "Box 8 (bottom-center)", "Box 9 (bottom-right)"
        };

        StringBuilder sceneLines = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            String desc = (scenes != null && i < scenes.size())
                    ? scenes.get(i).getPrompt()
                    : "Scene " + (i + 1) + " illustrating " + wordsCsv;
            sceneLines.append(positions[i]).append(": ").append(desc).append("\n");
        }

        String masterPrompt = String.format(
                "Strictly follow the 3x3 grid template of input_image_0 with 9 isolated rectangular boxes (3 rows by 3 columns). "
                        + "Keep every character and object completely inside its own box without crossing any borders. "
                        + "Wholesome, family-friendly, G-rated educational illustration for students.\n"
                        + "Art style: %s.\n"
                        + "Consistent main character in every box: %s.\n"
                        + "9 scenes illustrating \"%s\":\n"
                        + "%s"
                        + "Exact 3x3 grid matching input_image_0, bold outlines, clear silhouettes, no overlapping characters, no text, no speech bubbles.",
                activeStyle, activeChar, wordsCsv, sceneLines.toString());

        String fallbackSafePrompt = String.format(
                "Strictly follow the 3x3 grid template of input_image_0 with 9 isolated rectangular boxes (3 rows by 3 columns). "
                        + "Wholesome, cheerful, G-rated educational storybook scenes for students.\n"
                        + "Art style: %s.\n"
                        + "Consistent friendly main character in every box: %s.\n"
                        + "9 peaceful adventure scenes learning English vocabulary (%s), exploring nature, libraries, and friendly towns.\n"
                        + "Exact 3x3 grid matching input_image_0, bold outlines, no text, no speech bubbles.",
                activeStyle, activeChar, wordsCsv);

        try {
            byte[] gridPng = createGridPng384x288();
            List<String> promptsToTry = List.of(
                    masterPrompt.length() > 2000 ? masterPrompt.substring(0, 2000) : masterPrompt,
                    fallbackSafePrompt.length() > 2000 ? fallbackSafePrompt.substring(0, 2000) : fallbackSafePrompt);

            HttpResponse<byte[]> response = null;
            String lastErrBody = "";
            int lastCode = 500;

            for (int attempt = 0; attempt < promptsToTry.size(); attempt++) {
                String currentPrompt = promptsToTry.get(attempt);
                String boundary = "----BunaryFluxGrid" + UUID.randomUUID().toString().replace("-", "");
                byte[] multipartBody = buildMultipartFormData(boundary, currentPrompt, "384", "288", gridPng);

                String endpoint = String.format(
                        "https://api.cloudflare.com/client/v4/accounts/%s/ai/run/@cf/black-forest-labs/flux-2-klein-4b",
                        accountId);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint))
                        .timeout(Duration.ofSeconds(120))
                        .header("Authorization", "Bearer " + apiToken)
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                        .build();

                response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
                lastCode = response.statusCode();

                if (lastCode >= 200 && lastCode < 300) {
                    break;
                }

                lastErrBody = new String(response.body(), StandardCharsets.UTF_8);
                log.warn("Cloudflare FLUX.2 attempt {} error [{}]: {}", attempt + 1, lastCode, lastErrBody);

                if (!lastErrBody.contains("3030")) {
                    break;
                }
            }

            if (response == null || lastCode < 200 || lastCode >= 300) {
                log.error("Cloudflare FLUX.2 API error [{}]: {}", lastCode, lastErrBody);
                throw new RuntimeException("Lỗi tạo ảnh Cloudflare FLUX.2: HTTP " + lastCode);
            }

            String contentType = response.headers().firstValue("Content-Type").orElse("");
            byte[] imageBytes;

            if (contentType.contains("application/json")) {
                JsonNode root = objectMapper.readTree(response.body());
                String base64Img = root.path("result").path("image").asText("");
                if (base64Img.isBlank()) {
                    base64Img = root.path("image").asText("");
                }
                if (base64Img.isBlank()) {
                    throw new RuntimeException("Không nhận được dữ liệu ảnh từ FLUX.2");
                }
                imageBytes = Base64.getDecoder().decode(base64Img);
            } else {
                imageBytes = response.body();
            }

            // Upload lên Cloudinary để lưu trữ nhẹ & cache nhanh
            try {
                return cloudinaryService.uploadBytes(imageBytes, "bunary/stories");
            } catch (Exception uploadEx) {
                log.warn("Cloudinary upload failed, falling back to inline base64 data URI: {}", uploadEx.getMessage());
                String mime = contentType.contains("png") ? "image/png" : "image/jpeg";
                return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
            }
        } catch (Exception e) {
            log.error("Failed to generate 3x3 grid image with FLUX.2: {}", e.getMessage(), e);
            throw new RuntimeException("Không thể tạo ảnh lưới 3x3: " + e.getMessage(), e);
        }
    }

    /**
     * Tạo ảnh PNG lưới 3x3 kích thước 384x288 làm ảnh mồi khóa khung cho
     * FLUX.2-klein-4b
     */
    private byte[] createGridPng384x288() throws Exception {
        int width = 384;
        int height = 288;
        int cellW = 128; // 384 / 3
        int cellH = 96; // 288 / 3
        int border = 2;

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int borderRgb = new Color(30, 30, 30).getRGB();
        int fillRgb = new Color(185, 185, 185).getRGB();

        for (int y = 0; y < height; y++) {
            boolean isRowBorder = (y % cellH) < border || (y % cellH) >= (cellH - border);
            for (int x = 0; x < width; x++) {
                boolean isColBorder = (x % cellW) < border || (x % cellW) >= (cellW - border);
                img.setRGB(x, y, (isRowBorder || isColBorder) ? borderRgb : fillRgb);
            }
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private byte[] buildMultipartFormData(
            String boundary, String prompt, String width, String height, byte[] pngBytes) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        String lineBreak = "\r\n";

        // prompt
        writeFormField(baos, boundary, "prompt", prompt);
        // width
        writeFormField(baos, boundary, "width", width);
        // height
        writeFormField(baos, boundary, "height", height);

        // input_image_0
        baos.write(("--" + boundary + lineBreak).getBytes(StandardCharsets.UTF_8));
        baos.write(("Content-Disposition: form-data; name=\"input_image_0\"; filename=\"grid.png\"" + lineBreak)
                .getBytes(StandardCharsets.UTF_8));
        baos.write(("Content-Type: image/png" + lineBreak + lineBreak).getBytes(StandardCharsets.UTF_8));
        baos.write(pngBytes);
        baos.write(lineBreak.getBytes(StandardCharsets.UTF_8));

        baos.write(("--" + boundary + "--" + lineBreak).getBytes(StandardCharsets.UTF_8));
        return baos.toByteArray();
    }

    private void writeFormField(ByteArrayOutputStream baos, String boundary, String name, String value)
            throws Exception {
        String part = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n";
        baos.write(part.getBytes(StandardCharsets.UTF_8));
    }

    private String extractJsonObject(String raw) {
        if (raw == null)
            return "{}";
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline != -1) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
            trimmed = trimmed.trim();
        }
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private void ensureTokenConfigured() {
        if (apiToken == null || apiToken.isBlank()) {
            throw new IllegalStateException("Chưa cấu hình CLOUDFLARE_API_TOKEN trong file .env của Backend!");
        }
    }

    public List<SceneDTO> parseScenesJson(String scenesJson) {
        if (scenesJson == null || scenesJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(scenesJson, new TypeReference<List<SceneDTO>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }
}
