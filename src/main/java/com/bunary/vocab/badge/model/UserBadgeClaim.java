package com.bunary.vocab.badge.model;

import java.time.Instant;
import java.util.UUID;

import com.bunary.vocab.badge.model.enums.StreakBadgeCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(name = "user_badge_claims", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_badge", columnNames = { "user_id", "badge_code" })
})
public class UserBadgeClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "badge_code", nullable = false, length = 32)
    private StreakBadgeCode badgeCode;

    @Column(name = "reward_xp", nullable = false)
    private int rewardXp;

    @Column(name = "reward_spark", nullable = false)
    private int rewardSpark;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    @PrePersist
    protected void onCreate() {
        if (claimedAt == null) {
            claimedAt = Instant.now();
        }
    }
}
