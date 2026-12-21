package com.bunary.vocab.review.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.review.dto.LearningReviewDTO;
import com.bunary.vocab.review.dto.LearningReviewRequest;
import com.bunary.vocab.review.model.LearningReviewTargetType;
import com.bunary.vocab.review.service.LearningReviewService;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class LearningReviewController {

    private final LearningReviewService learningReviewService;
    private final SecurityUtil securityUtil;

    @GetMapping
    public ResponseEntity<SuccessReponseDTO<List<LearningReviewDTO>>> getReviews(
            @RequestParam LearningReviewTargetType targetType,
            @RequestParam Long targetId) {
        UUID userId = resolveCurrentUserIdOrNull();
        return ResponseEntity.ok(SuccessReponseDTO.<List<LearningReviewDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(learningReviewService.getReviews(targetType, targetId, userId))
                .build());
    }

    @PostMapping
    public ResponseEntity<SuccessReponseDTO<LearningReviewDTO>> addOrUpdateReview(
            @RequestBody LearningReviewRequest request) {
        UUID userId = securityUtil.getCurrentUserId();
        LearningReviewDTO saved = learningReviewService.addOrUpdateReview(userId, request);
        return ResponseEntity.status(201).body(SuccessReponseDTO.<LearningReviewDTO>builder()
                .statusCode(201)
                .message("Đã gửi đánh giá")
                .data(saved)
                .build());
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteReview(@PathVariable Long reviewId) {
        UUID userId = securityUtil.getCurrentUserId();
        learningReviewService.deleteReview(userId, reviewId);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã xóa đánh giá")
                .build());
    }

    private UUID resolveCurrentUserIdOrNull() {
        try {
            return securityUtil.getCurrentUser()
                    .map(UUID::fromString)
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}
