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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kho lưu trữ & Cache truyện ngắn AI Storyteller được sinh từ bộ từ vựng
 * Giúp tiết kiệm chi phí gọi Gemini/OpenAI API và chia sẻ giữa cộng đồng người học
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "wordset_ai_stories",
    indexes = {
        @Index(name = "idx_story_wordset", columnList = "wordset_id")
    }
)
public class WordSetAiStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wordset_id", nullable = false)
    private WordSet wordSet;

    /**
     * Tác giả tạo ra câu chuyện (null nếu do hệ thống sinh mặc định)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 255)
    private String title;

    /**
     * Nội dung câu chuyện bằng Tiếng Anh
     */
    @Column(name = "story_en", columnDefinition = "TEXT", nullable = false)
    private String storyEn;

    /**
     * Bản dịch nghĩa song ngữ Tiếng Việt
     */
    @Column(name = "story_vi", columnDefinition = "TEXT", nullable = false)
    private String storyVi;

    /**
     * Danh sách các từ vựng mục tiêu được lồng ghép trong truyện (dạng chuỗi phân tách bởi dấu phẩy hoặc JSON)
     */
    @Column(name = "highlight_words", columnDefinition = "TEXT")
    private String highlightWords;

    /**
     * Phong cách vẽ minh họa truyện tranh 3x3
     */
    @Column(length = 500)
    private String style;

    /**
     * Mô tả nhân vật chính đồng nhất qua 9 khung hình
     */
    @Column(name = "character_desc", columnDefinition = "TEXT")
    private String characterDesc;

    /**
     * JSON chứa 9 cảnh truyện tranh [{prompt, caption, captionVi}]
     */
    @Column(name = "scenes_json", columnDefinition = "LONGTEXT")
    private String scenesJson;

    /**
     * Đường dẫn ảnh lưới 3x3 (384x288) chứa 9 khung hình
     */
    @Column(name = "grid_image_url", columnDefinition = "LONGTEXT")
    private String gridImageUrl;

    /**
     * Số lượt yêu thích câu chuyện
     */
    @Builder.Default
    @Column(name = "likes_count", nullable = false)
    private Integer likesCount = 0;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
