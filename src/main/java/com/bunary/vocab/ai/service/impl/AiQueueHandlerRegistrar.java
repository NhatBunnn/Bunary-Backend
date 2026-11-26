package com.bunary.vocab.ai.service.impl;

import org.springframework.stereotype.Component;

import com.bunary.vocab.ai.dto.request.AiStoryQueuePayload;
import com.bunary.vocab.ai.dto.request.SuggestWordsReqDTO;
import com.bunary.vocab.ai.model.AiTicketType;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.ai.service.IAiUsageService;
import com.bunary.vocab.learning.service.IAdaptiveLearningSvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

/**
 * Đăng ký các hàm xử lý nền vào AiQueueService cho từng loại AiTicketType.
 */
@Component
@RequiredArgsConstructor
public class AiQueueHandlerRegistrar {

    private final IAiQueueService aiQueueService;
    private final IAiUsageService aiUsageService;
    private final IAdaptiveLearningSvc adaptiveLearningSvc;
    private final ObjectMapper objectMapper;

    @PostConstruct
    public void registerHandlers() {
        aiQueueService.registerHandler(AiTicketType.VOCAB_SUGGEST, (userId, payloadJson) -> {
            SuggestWordsReqDTO req = deserialize(payloadJson, SuggestWordsReqDTO.class);
            return aiUsageService.suggestWordsForUser(userId, req);
        });

        aiQueueService.registerHandler(AiTicketType.AI_STORY, (userId, payloadJson) -> {
            AiStoryQueuePayload payload = deserialize(payloadJson, AiStoryQueuePayload.class);
            return adaptiveLearningSvc.generateStoryForUser(userId, payload.getWordSetId(), payload.getReq());
        });
    }

    private <T> T deserialize(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Không thể đọc payload tác vụ AI", e);
        }
    }
}
