package com.bunary.vocab.ai.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bunary.vocab.ai.dto.response.AutoFillWordDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // Models in priority order
    private static final String[] CANDIDATE_MODELS = {
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash",
            "gemini-3.1-flash-lite"
    };

    /**
     * Call Gemini to suggest vocabulary words given topic, level, and count.
     */
    public List<AutoFillWordDTO> suggestVocabulary(String topic, String level, int count) {
        if (count <= 0) count = 10;
        if (count > 50) count = 50;

        String levelText = (level != null && !level.trim().isEmpty() && !level.equalsIgnoreCase("ALL"))
                ? "CEFR level " + level.trim()
                : "suitable general CEFR levels (from A1 to B2)";

        String systemPrompt = String.format(
                "You are an English language educator. Generate exactly %d English vocabulary words related to the topic: '%s' at %s.\n" +
                "Requirements:\n" +
                "- Each word must be a commonly used English term or idiom.\n" +
                "- Provide accurate IPA phonetic transcription.\n" +
                "- Provide part of speech (noun, verb, adjective, adverb, etc.).\n" +
                "- Provide Vietnamese meaning that is clear and natural.\n" +
                "- Provide a natural English example sentence demonstrating the word.\n" +
                "- Provide the Vietnamese translation of that example sentence.\n" +
                "- Return ONLY a JSON array of objects with the exact keys: 'word', 'ipa', 'partOfSpeech', 'meaning', 'example', 'exampleMeaning'.\n" +
                "- Do NOT include any markdown code blocks, backticks, or other text outside the JSON array.",
                count, topic, levelText
        );

        Map<String, Object> requestPayload = new HashMap<>();
        List<Map<String, Object>> contents = new ArrayList<>();
        Map<String, Object> content = new HashMap<>();
        List<Map<String, Object>> parts = new ArrayList<>();
        Map<String, Object> part = new HashMap<>();
        part.put("text", systemPrompt);
        parts.add(part);
        content.put("parts", parts);
        contents.add(content);
        requestPayload.put("contents", contents);

        String jsonBody;
        try {
            jsonBody = objectMapper.writeValueAsString(requestPayload);
        } catch (Exception e) {
            log.error("Failed to serialize Gemini request", e);
            throw new RuntimeException("Lỗi cấu trúc dữ liệu gửi AI: " + e.getMessage());
        }

        Exception lastException = null;

        for (String modelName : CANDIDATE_MODELS) {
            try {
                String url = String.format(
                        "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s",
                        modelName, apiKey
                );

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(30))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    List<AutoFillWordDTO> parsed = parseGeminiResponse(response.body());
                    if (!parsed.isEmpty()) {
                        log.info("Gemini model {} returned {} words successfully", modelName, parsed.size());
                        return parsed;
                    }
                } else {
                    log.warn("Gemini model {} returned HTTP {}: {}", modelName, response.statusCode(), response.body());
                }
            } catch (Exception e) {
                log.warn("Error calling Gemini model {}: {}", modelName, e.getMessage());
                lastException = e;
            }
        }

        if (lastException != null) {
            throw new RuntimeException("Không thể kết nối đến Gemini AI: " + lastException.getMessage());
        }
        throw new RuntimeException("Gemini AI hiện không phản hồi. Vui lòng thử lại sau giây lát.");
    }

    private List<AutoFillWordDTO> parseGeminiResponse(String responseBody) {
        List<AutoFillWordDTO> list = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                return list;
            }

            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                return list;
            }

            String text = parts.get(0).path("text").asText("");
            if (text.isEmpty()) {
                return list;
            }

            // Clean up possible markdown code fences
            String cleaned = text.trim();
            if (cleaned.startsWith("```json")) {
                cleaned = cleaned.substring(7);
            } else if (cleaned.startsWith("```")) {
                cleaned = cleaned.substring(3);
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();

            List<Map<String, Object>> rawList = objectMapper.readValue(
                    cleaned, new TypeReference<List<Map<String, Object>>>() {}
            );

            for (Map<String, Object> map : rawList) {
                String word = map.get("word") != null ? map.get("word").toString().trim() : "";
                if (word.isEmpty()) continue;

                String ipa = map.get("ipa") != null ? map.get("ipa").toString().trim() : "";
                String partOfSpeech = map.get("partOfSpeech") != null ? map.get("partOfSpeech").toString().trim() : "";
                String meaning = map.get("meaning") != null ? map.get("meaning").toString().trim() : "";
                String example = map.get("example") != null ? map.get("example").toString().trim() : "";
                String exampleMeaning = map.get("exampleMeaning") != null ? map.get("exampleMeaning").toString().trim() : "";

                list.add(AutoFillWordDTO.builder()
                        .term(word)
                        .ipa(ipa)
                        .partOfSpeech(partOfSpeech)
                        .meaning(meaning)
                        .example(example)
                        .exampleMeaning(exampleMeaning)
                        .thumbnail(null)
                        .found(false)
                        .build());
            }
        } catch (Exception e) {
            log.error("Failed to parse Gemini response text: {}", responseBody, e);
        }
        return list;
    }
}
