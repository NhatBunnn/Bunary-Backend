package com.bunary.vocab.learning.model;

import java.time.Instant;
import java.time.LocalDate;

import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.word.model.Word;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Tiến trình trí nhớ từng từ theo thuật toán SuperMemo-2 (SM-2)
 * Cung cấp dữ liệu cho Thanh Chẩn Đoán Trí Nhớ (X-quang) & Thuật toán Adaptive Learning
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "user_word_progress",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_word", columnNames = {"user_id", "word_id"})
    },
    indexes = {
        @Index(name = "idx_user_next_review", columnList = "user_id, next_review_date"),
        @Index(name = "idx_user_status", columnList = "user_id, status")
    }
)
public class UserWordProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_id", nullable = false)
    private Word word;

    /**
     * Số lần nhớ đúng liên tiếp (n trong SM-2)
     */
    @Builder.Default
    @Column(nullable = false)
    private Integer repetitions = 0;

    /**
     * Hệ số dễ nhớ Easiness Factor (EF, mặc định 2.5, cận dưới 1.3)
     */
    @Builder.Default
    @Column(name = "easiness_factor", nullable = false)
    private Double easinessFactor = 2.5;

    /**
     * Khoảng cách ngày ôn tập tiếp theo (Interval I, tính bằng ngày)
     */
    @Builder.Default
    @Column(name = "interval_days", nullable = false)
    private Integer intervalDays = 1;

    /**
     * Ngày đến hạn cần ôn tập (Hôm nay + intervalDays)
     */
    @Column(name = "next_review_date", nullable = false)
    private LocalDate nextReviewDate;

    /**
     * Trạng thái chẩn đoán trí nhớ (X-quang): LEARNED (🟢), LEARNING (🟡), UNLEARNED (🔴)
     */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private MemoryStatusEnum status = MemoryStatusEnum.UNLEARNED;

    /**
     * Thời điểm tương tác cuối cùng với từ này
     */
    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    /**
     * Thời điểm bắt đầu học từ này
     */
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        if (lastReviewedAt == null) {
            lastReviewedAt = Instant.now();
        }
        if (nextReviewDate == null) {
            nextReviewDate = LocalDate.now().plusDays(intervalDays != null ? intervalDays : 1);
        }
        if (status == null) {
            status = MemoryStatusEnum.UNLEARNED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        lastReviewedAt = Instant.now();
    }
}
