package com.bunary.vocab.review.service;

import java.util.List;
import java.util.UUID;

import com.bunary.vocab.review.dto.LearningReviewDTO;
import com.bunary.vocab.review.dto.LearningReviewRequest;
import com.bunary.vocab.review.model.LearningReviewTargetType;

public interface LearningReviewService {

    List<LearningReviewDTO> getReviews(LearningReviewTargetType targetType, Long targetId, UUID currentUserId);

    LearningReviewDTO addOrUpdateReview(UUID userId, LearningReviewRequest request);

    void deleteReview(UUID userId, Long reviewId);
}
