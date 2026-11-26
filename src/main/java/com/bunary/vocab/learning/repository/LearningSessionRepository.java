package com.bunary.vocab.learning.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.learning.model.LearningSession;

@Repository
public interface LearningSessionRepository extends JpaRepository<LearningSession, UUID> {

       Optional<LearningSession> findByIdAndUserId(UUID id, UUID userId);

       @Modifying
       @Query("UPDATE LearningSession s SET s.used = true, s.usedAt = :usedAt " +
                     "WHERE s.id = :id AND s.user.id = :userId AND s.used = false")
       int markUsedIfUnused(
                     @Param("id") UUID id,
                     @Param("userId") UUID userId,
                     @Param("usedAt") Instant usedAt);

       long countByUserIdAndUsedTrueAndUsedAtGreaterThanEqualAndUsedAtLessThan(
                     UUID userId, Instant start, Instant end);

       @Query("SELECT COUNT(DISTINCT s.wordSet.id) FROM LearningSession s " +
                     "WHERE s.user.id = :userId AND s.used = true AND s.usedAt >= :start AND s.usedAt < :end")
       long countDistinctWordSetByUserAndPeriod(
                     @Param("userId") UUID userId,
                     @Param("start") Instant start,
                     @Param("end") Instant end);

       @Query("SELECT s.usedAt FROM LearningSession s " +
                     "WHERE s.user.id = :userId AND s.used = true AND s.usedAt >= :start AND s.usedAt < :end")
       List<Instant> findUsedAtByUserAndPeriod(
                     @Param("userId") UUID userId,
                     @Param("start") Instant start,
                     @Param("end") Instant end);
}
