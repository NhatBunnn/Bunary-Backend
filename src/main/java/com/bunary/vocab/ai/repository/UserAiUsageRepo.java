package com.bunary.vocab.ai.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.ai.model.UserAiUsage;

@Repository
public interface UserAiUsageRepo extends JpaRepository<UserAiUsage, Long> {
    Optional<UserAiUsage> findByUserId(UUID userId);
}
