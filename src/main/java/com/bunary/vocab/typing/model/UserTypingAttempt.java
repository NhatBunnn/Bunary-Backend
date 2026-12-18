package com.bunary.vocab.typing.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
    name = "user_typing_attempts",
    indexes = {
        @Index(name = "idx_uta_user_lesson", columnList = "userId, lessonId, createdAt")
    }
)
public class UserTypingAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Long lessonId;

    @Column(nullable = false, length = 20)
    private String mode; // SHADOW | CLOZE | DICTATION | RECALL | TEST

    @Column(nullable = false)
    private Integer accuracy;

    @Column(nullable = false)
    private Integer durationSec;

    @Column(nullable = false)
    private Integer completedSentences;

    @Column(nullable = false)
    private Integer totalSentences;

    @Builder.Default
    @Column(nullable = false)
    private Boolean passed = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
