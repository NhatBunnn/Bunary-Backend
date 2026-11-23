package com.bunary.vocab.ai.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_ai_usage")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAiUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Builder.Default
    @Column(name = "daily_limit", nullable = false)
    private int dailyLimit = 10;

    @Builder.Default
    @Column(name = "daily_used", nullable = false)
    private int dailyUsed = 0;

    @Builder.Default
    @Column(name = "bonus_credits", nullable = false)
    private int bonusCredits = 0;

    @Column(name = "last_reset_date", nullable = false)
    private LocalDate lastResetDate;

    @Builder.Default
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
