package com.bunary.vocab.typing.service;

import java.util.List;
import java.util.UUID;

import com.bunary.vocab.typing.dto.TypingAttemptRequest;
import com.bunary.vocab.typing.dto.TypingAttemptResponse;
import com.bunary.vocab.typing.dto.TypingLessonDTO;
import com.bunary.vocab.typing.dto.TypingTopicDTO;
import com.bunary.vocab.typing.dto.TypingUgcOverviewDTO;

public interface TypingService {

    List<TypingTopicDTO> getPublishedTopics(UUID userId);

    TypingTopicDTO getPublishedTopicBySlug(String slug, UUID userId);

    TypingAttemptResponse submitAttempt(UUID userId, TypingAttemptRequest request);

    // User-generated content (UGC)
    TypingUgcOverviewDTO getUgcOverview(UUID userId);

    TypingLessonDTO getStandaloneLessonBySlug(String slug, UUID userId);

    TypingTopicDTO createUserTopic(UUID userId, TypingTopicDTO dto);

    TypingLessonDTO createUserLesson(UUID userId, TypingLessonDTO dto);

    void deleteUserTopic(UUID userId, Long topicId);

    void deleteUserLesson(UUID userId, Long lessonId);

    TypingTopicDTO toggleUserTopicVisibility(UUID userId, Long topicId);

    TypingLessonDTO toggleUserLessonVisibility(UUID userId, Long lessonId);

    // Admin CMS
    List<TypingTopicDTO> getAllTopicsForAdmin();

    TypingTopicDTO upsertTopic(String slug, TypingTopicDTO dto);

    TypingTopicDTO togglePublishTopic(String slug);

    void deleteTopic(String slug);
}
