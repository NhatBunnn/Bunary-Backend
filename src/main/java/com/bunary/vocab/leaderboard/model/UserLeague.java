package com.bunary.vocab.leaderboard.model;

import java.time.Instant;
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
import jakarta.persistence.PreUpdate;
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
@Table(name = "user_leagues")
public class UserLeague {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_tier", nullable = false)
    @Builder.Default
    private LeagueTier currentTier = LeagueTier.SILVER;

    @Column(nullable = false)
    @Builder.Default
    private boolean unlocked = false;

    @Column(name = "weekly_xp", nullable = false)
    @Builder.Default
    private int weeklyXp = 0;

    @Column(name = "weekly_joined", nullable = false)
    @Builder.Default
    private boolean weeklyJoined = false;

    @Column(name = "last_rank")
    private Integer lastRank;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onTouch() {
        updatedAt = Instant.now();
    }
}
