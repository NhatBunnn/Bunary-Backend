package com.bunary.vocab.ai.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.bunary.vocab.ai.dto.response.AutoFillWordDTO;
import com.bunary.vocab.ai.dto.response.GeminiSuggestResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {

    private final LlmClientService llmClientService;
    private final ObjectMapper objectMapper;

    /**
     * Gợi ý bộ từ vựng bằng AI dùng LlmClientService dùng chung (Gemini -> Fallback Groq).
     */
    public GeminiSuggestResult suggestVocabulary(String topic, String level, int count) {
        if (count <= 0) count = 10;
        if (count > 50) count = 50;

        String levelText = (level != null && !level.trim().isEmpty() && !level.equalsIgnoreCase("ALL"))
                ? "CEFR level " + level.trim()
                : "suitable general CEFR levels (from A1 to B2)";

        String systemPrompt = "You are an English language educator. Output ONLY a valid JSON object matching the schema.";
        String userPrompt = String.format(
                "Generate a vocabulary set related to the topic: '%s' at %s.\n" +
                        "Requirements:\n" +
                        "- Provide a natural, engaging, and concise Vietnamese description (1-2 sentences) introducing this vocabulary set.\n" +
                        "- Generate exactly %d English vocabulary words related to the topic.\n" +
                        "- Each word must be a commonly used English term or idiom.\n" +
                        "- Provide accurate IPA phonetic transcription.\n" +
                        "- Provide part of speech (noun, verb, adjective, adverb, etc.).\n" +
                        "- Provide Vietnamese meaning that is clear and natural.\n" +
                        "- Provide a natural English example sentence demonstrating the word.\n" +
                        "- Provide the Vietnamese translation of that example sentence.\n" +
                        "- Return ONLY a JSON object with two keys:\n" +
                        "  1. 'description': a string containing the 1-2 sentence Vietnamese description.\n" +
                        "  2. 'words': a JSON array of objects with the exact keys: 'word', 'ipa', 'partOfSpeech', 'meaning', 'example', 'exampleMeaning'.",
                topic, levelText, count);

        String jsonText = llmClientService.generateJson(systemPrompt, userPrompt, 0.7, 2500);
        return parseAiTextJson(jsonText);
    }

    private GeminiSuggestResult parseAiTextJson(String cleanedJson) {
        List<AutoFillWordDTO> list = new ArrayList<>();
        String description = "";
        if (cleanedJson == null || cleanedJson.isBlank()) {
            return GeminiSuggestResult.builder().description("").words(list).build();
        }

        try {
            JsonNode parsedJson = objectMapper.readTree(cleanedJson);
            JsonNode wordsNode = null;
            if (parsedJson.isObject()) {
                if (parsedJson.has("description")) {
                    description = parsedJson.get("description").asText("");
                }
                if (parsedJson.has("words") && parsedJson.get("words").isArray()) {
                    wordsNode = parsedJson.get("words");
                }
            } else if (parsedJson.isArray()) {
                wordsNode = parsedJson;
            }

            if (wordsNode != null && wordsNode.isArray()) {
                for (JsonNode node : wordsNode) {
                    String word = node.path("word").asText("").trim();
                    if (word.isEmpty()) continue;

                    list.add(AutoFillWordDTO.builder()
                            .term(word)
                            .ipa(node.path("ipa").asText("").trim())
                            .partOfSpeech(node.path("partOfSpeech").asText("").trim())
                            .meaning(node.path("meaning").asText("").trim())
                            .example(node.path("example").asText("").trim())
                            .exampleMeaning(node.path("exampleMeaning").asText("").trim())
                            .thumbnail(null)
                            .found(false)
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse AI suggest response: {}", cleanedJson, e);
        }

        return GeminiSuggestResult.builder()
                .description(description)
                .words(list)
                .build();
    }
}
