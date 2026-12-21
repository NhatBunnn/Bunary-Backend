package com.bunary.vocab.wordset.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bunary.vocab.wordset.dto.request.WordSetTopicRequest;
import com.bunary.vocab.wordset.dto.response.WordSetTopicDTO;

public interface WordSetTopicService {

    Map<String, List<WordSetTopicDTO>> getTopicsOverview(UUID currentUserId);

    WordSetTopicDTO getTopicDetail(Long topicId, UUID currentUserId);

    WordSetTopicDTO createTopic(UUID userId, WordSetTopicRequest request);

    void attachWordSet(UUID userId, Long topicId, Long wordSetId);

    void deleteTopic(UUID userId, Long topicId);

    // Admin CMS
    List<WordSetTopicDTO> getSystemTopicsForAdmin();

    WordSetTopicDTO upsertSystemTopic(Long topicId, WordSetTopicDTO dto, UUID adminUserId);

    void deleteSystemTopic(Long topicId);

    boolean toggleWordSetSystemFlag(Long wordSetId);
}
