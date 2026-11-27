package com.bunary.vocab.learning.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.learning.model.UserWordProgress;
import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;

@Repository
public interface UserWordProgressRepository extends JpaRepository<UserWordProgress, Long>, JpaSpecificationExecutor<UserWordProgress> {

    Optional<UserWordProgress> findByUserIdAndWordId(UUID userId, Long wordId);

    long countByUserIdAndWord_WordSet_IdAndStatus(UUID userId, Long wordSetId, MemoryStatusEnum status);

    long countByUserIdAndStatus(UUID userId, MemoryStatusEnum status);

    long countByUserIdAndNextReviewDateLessThanEqual(UUID userId, LocalDate reviewDate);

    long countByUserIdAndWord_WordSet_Id(UUID userId, Long wordSetId);

    @Query("SELECT uwp FROM UserWordProgress uwp WHERE uwp.user.id = :userId AND uwp.word.wordSet.id = :wordSetId AND uwp.nextReviewDate <= :reviewDate ORDER BY uwp.nextReviewDate ASC")
    List<UserWordProgress> findWordsDueForReview(
        @Param("userId") UUID userId,
        @Param("wordSetId") Long wordSetId,
        @Param("reviewDate") LocalDate reviewDate
    );

    long countByUserIdAndLastReviewedAtGreaterThanEqualAndLastReviewedAtLessThan(
        UUID userId, Instant start, Instant end);

    @Query("SELECT uwp.lastReviewedAt FROM UserWordProgress uwp WHERE uwp.user.id = :userId AND uwp.lastReviewedAt >= :start AND uwp.lastReviewedAt < :end")
    List<Instant> findLastReviewedAtByUserAndPeriod(
        @Param("userId") UUID userId,
        @Param("start") Instant start,
        @Param("end") Instant end);
}
