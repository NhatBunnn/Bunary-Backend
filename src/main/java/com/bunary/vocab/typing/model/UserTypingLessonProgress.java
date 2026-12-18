package com.bunary.vocab.typing.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
    name = "user_typing_lesson_progress",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_utlp_user_lesson", columnNames = {"userId", "lessonId"})
    },
    indexes = {
        @Index(name = "idx_utlp_user", columnList = "userId")
    }
)
public class UserTypingLessonProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Long lessonId;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isCompleted = false;

    @Builder.Default
    @Column(nullable = false)
    private Integer bestTestAccuracy = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer bestDurationSec = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer attemptsCount = 0;

    private Instant completedAt;

    private Instant lastPracticedAt;
}
