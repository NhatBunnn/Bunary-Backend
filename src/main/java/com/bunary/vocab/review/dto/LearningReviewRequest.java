package com.bunary.vocab.review.dto;

import com.bunary.vocab.review.model.LearningReviewTargetType;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LearningReviewRequest {
    private LearningReviewTargetType targetType;
    private Long targetId;
    private Integer rating;
    private String comment;
}
