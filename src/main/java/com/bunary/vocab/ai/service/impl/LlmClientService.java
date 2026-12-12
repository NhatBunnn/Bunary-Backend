package com.bunary.vocab.ai.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Client dùng chung cho toàn hệ thống để gọi AI tạo văn bản/JSON:
 * Tự động thử lần lượt các model Gemini và tự động fallback sang Groq AI khi Gemini quá tải (503/429/timeout).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmClientService {

    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String GEMINI_COOLDOWN_KEY = "ai:cooldown:gemini";
    private static final String GEMINI_RPM_KEY = "ai:rpm:gemini";
    private static final int GEMINI_MAX_RPM = 15;
    private static final Duration GEMINI_COOLDOWN_DURATION = Duration.ofSeconds(60);

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${groq.api.key:}")
    private String groqApiKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final List<String> GEMINI_MODELS = List.of(
            "gemini-3.5-flash-lite",
            "gemini-3.5-flash",
            "gemini-flash-lite-latest"
    );

    private static final List<String> GROQ_MODELS = List.of(
            "qwen/qwen3.8-27b",
            "openai/gpt-oss-20b"
    );

    /**
     * Gọi AI sinh kết quả dạng JSON chuẩn (Gemini -> Fallback Groq).
     */
    public String generateJson(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
        return generateJson(systemPrompt, userPrompt, temperature, maxTokens, 12);
    }

    /**
     * Gọi AI sinh kết quả dạng JSON chuẩn với timeout tùy chỉnh (Gemini -> Fallback Groq).
     */
    public String generateJson(String systemPrompt, String userPrompt, double temperature, int maxTokens, int timeoutSeconds) {
        String combinedPrompt = (systemPrompt != null && !systemPrompt.isBlank())
                ? systemPrompt + "\n\n" + userPrompt
                : userPrompt;

        int lastStatus = 0;

        // 1. Thử lần lượt các model Gemini (bỏ qua nếu đang cooldown 60s hoặc vừa chạm ngưỡng 15 RPM)
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            if (isGeminiInCooldown() || isGeminiRpmLimitReached()) {
                log.info("Gemini is in 60s cooldown or reached {} RPM, skipping directly to Groq fallback.", GEMINI_MAX_RPM);
            } else {
                for (String model : GEMINI_MODELS) {
                    try {
                        Map<String, Object> payload = Map.of(
                                "contents", List.of(Map.of("parts", List.of(Map.of("text", combinedPrompt)))),
                                "generationConfig", Map.of(
                                        "temperature", temperature,
                                        "responseMimeType", "application/json"
                                )
                        );

                        String endpoint = String.format(
                                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s",
                                model, geminiApiKey.trim()
                        );

                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(endpoint))
                                .timeout(Duration.ofSeconds(Math.max(10, timeoutSeconds)))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                                .build();

                        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                        lastStatus = response.statusCode();

                        if (lastStatus >= 200 && lastStatus < 300) {
                            JsonNode root = objectMapper.readTree(response.body());
                            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
                            if (!text.isBlank()) {
                                log.info("LLM success via Gemini [{}]", model);
                                return stripMarkdownFences(text);
                            }
                        } else if (lastStatus == 429) {
                            log.warn("Gemini [{}] hit HTTP 429 rate limit. Activating 60s cooldown and falling back to Groq.", model);
                            activateGeminiCooldown();
                            break;
                        } else {
                            log.warn("Gemini [{}] returned HTTP {}: {}", model, lastStatus, response.body());
                        }
                    } catch (Exception e) {
                        log.warn("Gemini [{}] exception: {}", model, e.getMessage());
                    }
                }
            }
        }

        // 2. Fallback sang Groq AI nếu Gemini quá tải / lỗi
        if (groqApiKey != null && !groqApiKey.isBlank()) {
            log.info("Gemini unavailable (HTTP {}), falling back to Groq AI...", lastStatus);
            String groqSystem = (systemPrompt != null && !systemPrompt.isBlank())
                    ? systemPrompt
                    : "You are a helpful assistant that outputs ONLY valid JSON.";

            for (String model : GROQ_MODELS) {
                try {
                    Map<String, Object> payload = Map.of(
                            "model", model,
                            "messages", List.of(
                                    Map.of("role", "system", "content", groqSystem),
                                    Map.of("role", "user", "content", userPrompt)
                            ),
                            "response_format", Map.of("type", "json_object"),
                            "temperature", temperature,
                            "max_tokens", maxTokens
                    );

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                            .timeout(Duration.ofSeconds(Math.max(25, timeoutSeconds)))
                            .header("Authorization", "Bearer " + groqApiKey.trim())
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                            .build();

                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                    lastStatus = response.statusCode();

                    if (lastStatus >= 200 && lastStatus < 300) {
                        JsonNode root = objectMapper.readTree(response.body());
                        String text = root.path("choices").path(0).path("message").path("content").asText("");
                        if (!text.isBlank()) {
                            log.info("LLM success via Groq fallback [{}]", model);
                            return stripMarkdownFences(text);
                        }
                    } else {
                        log.warn("Groq [{}] returned HTTP {}: {}", model, lastStatus, response.body());
                    }
                } catch (Exception e) {
                    log.warn("Groq [{}] exception: {}", model, e.getMessage());
                }
            }
        }

        throw new RuntimeException("AI hiện đang quá tải hoặc không phản hồi (HTTP " + lastStatus + "). Vui lòng thử lại sau giây lát!");
    }

    private boolean isGeminiRpmLimitReached() {
        try {
            Long count = redisTemplate.opsForValue().increment(GEMINI_RPM_KEY);
            if (count != null && count == 1L) {
                redisTemplate.expire(GEMINI_RPM_KEY, Duration.ofSeconds(60));
            }
            if (count != null && count >= GEMINI_MAX_RPM) {
                log.warn("Gemini reached {} RPM limit (count={}). Activating 60s cooldown and falling back to Groq.",
                        GEMINI_MAX_RPM, count);
                activateGeminiCooldown();
                return true;
            }
            return false;
        } catch (Exception e) {
            log.warn("Failed to track Gemini RPM in Redis: {}", e.getMessage());
            return false;
        }
    }

    private boolean isGeminiInCooldown() {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(GEMINI_COOLDOWN_KEY));
        } catch (Exception e) {
            log.warn("Failed to check Gemini cooldown in Redis: {}", e.getMessage());
            return false;
        }
    }

    private void activateGeminiCooldown() {
        try {
            redisTemplate.opsForValue().set(GEMINI_COOLDOWN_KEY, "1", GEMINI_COOLDOWN_DURATION);
        } catch (Exception e) {
            log.warn("Failed to set Gemini cooldown in Redis: {}", e.getMessage());
        }
    }

    public String stripMarkdownFences(String raw) {
        if (raw == null) return "{}";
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
}
