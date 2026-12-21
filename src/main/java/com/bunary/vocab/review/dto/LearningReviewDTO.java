package com.bunary.vocab.review.dto;

import java.time.Instant;
import java.util.UUID;

import com.bunary.vocab.review.model.LearningReviewTargetType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningReviewDTO {
    private Long id;
    private LearningReviewTargetType targetType;
    private Long targetId;
    private UUID userId;
    private String authorName;
    private Integer rating;
    private String comment;
    private Instant createdAt;
    private Boolean isOwner;
}
