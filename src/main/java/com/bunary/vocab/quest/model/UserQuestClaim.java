package com.bunary.vocab.quest.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "user_quest_claims", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_quest_period", columnNames = { "user_id", "quest_code", "period_key" })
})
public class UserQuestClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "quest_code", nullable = false, length = 64)
    private String questCode;

    @Column(name = "period_key", nullable = false, length = 32)
    private String periodKey;

    @Column(name = "reward_spark", nullable = false)
    private int rewardSpark;

    @Column(name = "reward_xp", nullable = false)
    private int rewardXp;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    @PrePersist
    protected void onCreate() {
        if (claimedAt == null) {
            claimedAt = Instant.now();
        }
    }
}
