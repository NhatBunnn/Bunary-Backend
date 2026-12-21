package com.bunary.vocab.review.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.review.model.LearningReview;
import com.bunary.vocab.review.model.LearningReviewTargetType;

public interface LearningReviewRepository extends JpaRepository<LearningReview, Long> {

    List<LearningReview> findAllByTargetTypeAndTargetIdOrderByCreatedAtDescIdDesc(
            LearningReviewTargetType targetType, Long targetId);

    Page<LearningReview> findAllByTargetTypeAndTargetId(
            LearningReviewTargetType targetType, Long targetId, Pageable pageable);

    Optional<LearningReview> findByTargetTypeAndTargetIdAndUserId(
            LearningReviewTargetType targetType, Long targetId, UUID userId);

    long countByTargetTypeAndTargetId(LearningReviewTargetType targetType, Long targetId);

    @Query("SELECT AVG(r.rating) FROM LearningReview r WHERE r.targetType = :targetType AND r.targetId = :targetId")
    Double findAvgRatingByTarget(
            @Param("targetType") LearningReviewTargetType targetType,
            @Param("targetId") Long targetId);
}
