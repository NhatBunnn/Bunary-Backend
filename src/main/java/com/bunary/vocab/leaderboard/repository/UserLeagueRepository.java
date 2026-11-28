package com.bunary.vocab.leaderboard.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.leaderboard.model.UserLeague;
import com.bunary.vocab.leaderboard.model.enums.LeagueTier;

@Repository
public interface UserLeagueRepository extends JpaRepository<UserLeague, Long> {

    Optional<UserLeague> findByUserId(UUID userId);

    List<UserLeague> findByUnlockedTrueAndWeeklyJoinedTrueAndCurrentTierOrderByWeeklyXpDesc(LeagueTier tier);

    List<UserLeague> findByUnlockedTrue();
}
