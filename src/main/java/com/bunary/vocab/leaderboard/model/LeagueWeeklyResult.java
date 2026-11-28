package com.bunary.vocab.leaderboard.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.bunary.vocab.leaderboard.model.enums.LeagueTier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "league_weekly_results")
public class LeagueWeeklyResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "week_start_date", nullable = false)
    private LocalDate weekStartDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_tier", nullable = false)
    private LeagueTier previousTier;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_tier", nullable = false)
    private LeagueTier newTier;

    @Column(name = "final_rank", nullable = false)
    private int finalRank;

    @Column(name = "total_participants", nullable = false)
    private int totalParticipants;

    @Column(name = "weekly_xp", nullable = false)
    private int weeklyXp;

    @Column(nullable = false)
    private String outcome; // PROMOTED, SAFE, SHIELDED, DEMOTED

    @Column(name = "reward_crystal", nullable = false)
    @Builder.Default
    private int rewardCrystal = 0;

    @Column(name = "reward_spark", nullable = false)
    @Builder.Default
    private int rewardSpark = 0;

    @Column(nullable = false)
    @Builder.Default
    private boolean claimed = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
