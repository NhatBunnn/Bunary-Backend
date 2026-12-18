package com.bunary.vocab.typing.service;

import java.util.List;
import java.util.UUID;

import com.bunary.vocab.typing.dto.TypingAttemptRequest;
import com.bunary.vocab.typing.dto.TypingAttemptResponse;
import com.bunary.vocab.typing.dto.TypingTopicDTO;

public interface TypingService {

    List<TypingTopicDTO> getPublishedTopics(UUID userId);

    TypingTopicDTO getPublishedTopicBySlug(String slug, UUID userId);

    TypingAttemptResponse submitAttempt(UUID userId, TypingAttemptRequest request);

    // Admin CMS
    List<TypingTopicDTO> getAllTopicsForAdmin();

    TypingTopicDTO upsertTopic(String slug, TypingTopicDTO dto);

    TypingTopicDTO togglePublishTopic(String slug);

    void deleteTopic(String slug);
}
