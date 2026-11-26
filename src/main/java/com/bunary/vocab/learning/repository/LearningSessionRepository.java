package com.bunary.vocab.learning.repository;

import java.time.Instant;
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
}
