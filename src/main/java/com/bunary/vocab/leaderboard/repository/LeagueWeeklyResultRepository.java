package com.bunary.vocab.leaderboard.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.leaderboard.model.LeagueWeeklyResult;

@Repository
public interface LeagueWeeklyResultRepository extends JpaRepository<LeagueWeeklyResult, Long> {

    Optional<LeagueWeeklyResult> findFirstByUserIdAndClaimedFalseOrderByCreatedAtDesc(UUID userId);
}
