package com.bunary.vocab.badge.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.badge.model.UserBadgeClaim;
import com.bunary.vocab.badge.model.enums.StreakBadgeCode;

@Repository
public interface UserBadgeClaimRepository extends JpaRepository<UserBadgeClaim, Long> {

    boolean existsByUserIdAndBadgeCode(UUID userId, StreakBadgeCode badgeCode);

    List<UserBadgeClaim> findByUserId(UUID userId);
}
