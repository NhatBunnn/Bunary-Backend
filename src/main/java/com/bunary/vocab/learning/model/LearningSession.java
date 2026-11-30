package com.bunary.vocab.learning.model;

import java.time.Instant;
import java.util.UUID;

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
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Phiên học 1 lần do Server cấp để chống replay API, chống tua nhanh và chấm
 * điểm Trạm 3 ở Backend.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "learning_sessions", indexes = {
        @Index(name = "idx_learning_session_user_ws", columnList = "user_id, wordset_id, stage, used")
})
public class LearningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wordset_id", nullable = false)
    private WordSet wordSet;

    /**
     * Trạm học: 1 (Flashcard), 2 (Trắc nghiệm phản xạ), 3 (Thử thách tính giờ)
     */
    @Column(nullable = false)
    private Integer stage;

    @Column(name = "word_count", nullable = false)
    private Integer wordCount;

    /**
     * JSON lưu map questionId -> correctOptionId cho Trạm 3 để Backend tự chấm
     * điểm.
     */
    @Lob
    @Column(name = "answer_key_json", columnDefinition = "TEXT")
    private String answerKeyJson;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Builder.Default
    @Column(nullable = false)
    private Boolean used = false;

    @Column(name = "used_at")
    private Instant usedAt;
}
