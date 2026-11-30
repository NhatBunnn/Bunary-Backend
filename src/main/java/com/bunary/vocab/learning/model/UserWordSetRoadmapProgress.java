package com.bunary.vocab.learning.model;

import java.time.Instant;

import com.bunary.vocab.user.model.User;
import com.bunary.vocab.wordset.model.WordSet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tiến trình Lộ trình 3 Chặng (Roadmap Stepper) & Kỷ lục Đua Top Bộ từ vựng
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "user_wordset_roadmap_progress", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_wordset", columnNames = { "user_id", "wordset_id" })
}, indexes = {
        @Index(name = "idx_stage3_leaderboard", columnList = "wordset_id, stage3_highest_score, stage3_duration_seconds"),
        @Index(name = "idx_user_wordset_step", columnList = "user_id, wordset_id, current_step")
})
public class UserWordSetRoadmapProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wordset_id", nullable = false)
    private WordSet wordSet;

    /**
     * Vị trí trạm hiện tại người học đang mở (1: Trạm 1, 2: Trạm 2, 3: Trạm 3, 4:
     * Mastered)
     */
    @Builder.Default
    @Column(name = "current_step", nullable = false)
    private Integer currentStep = 1;

    /**
     * Điều kiện vượt Trạm 1: Đã lật 100% thẻ Flashcard
     */
    @Builder.Default
    @Column(name = "stage1_completed", nullable = false)
    private Boolean stage1Completed = false;

    /**
     * Điều kiện vượt Trạm 2: Điểm trắc nghiệm cao nhất ở Trạm 2 (%)
     */
    @Builder.Default
    @Column(name = "stage2_highest_score", nullable = false)
    private Integer stage2HighestScore = 0;

    /**
     * Điểm thi thử thách cao nhất ở Trạm 3 (%)
     */
    @Builder.Default
    @Column(name = "stage3_highest_score", nullable = false)
    private Integer stage3HighestScore = 0;

    /**
     * Thời gian hoàn thành Trạm 3 (tính bằng giây, dùng để xếp hạng Leaderboard Top
     * 5)
     */
    @Builder.Default
    @Column(name = "stage3_duration_seconds", nullable = false)
    private Integer stage3DurationSeconds = 0;

    /**
     * Đã tốt nghiệp bộ từ (Mastered)
     */
    @Builder.Default
    @Column(name = "is_mastered", nullable = false)
    private Boolean isMastered = false;

    /**
     * Thời điểm tốt nghiệp bộ từ lần đầu tiên (dùng để chống farm nhiệm vụ)
     */
    @Column(name = "mastered_at")
    private Instant masteredAt;

    /**
     * Đã mở khóa phần thưởng truyện ngắn AI Storyteller
     */
    @Builder.Default
    @Column(name = "unlocked_story", nullable = false)
    private Boolean unlockedStory = false;

    /**
     * Thời điểm tương tác học gần nhất trong bộ từ này
     */
    @Column(name = "last_studied_at")
    private Instant lastStudiedAt;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        lastStudiedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
        lastStudiedAt = Instant.now();
    }
}
