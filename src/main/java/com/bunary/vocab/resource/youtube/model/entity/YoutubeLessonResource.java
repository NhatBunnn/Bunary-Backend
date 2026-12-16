package com.bunary.vocab.resource.youtube.model.entity;

import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
    name = "youtube_lesson_resources",
    indexes = {
        @Index(name = "idx_yt_lesson_filter", columnList = "isPublished, topic, level, createdAt"),
        @Index(name = "idx_yt_lesson_youtube_id", columnList = "youtubeId", unique = true)
    }
)
public class YoutubeLessonResource extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String youtubeId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 120)
    private String channelName;

    @Column(length = 500)
    private String thumbnailUrl;

    @Column(nullable = false)
    private Integer durationSeconds;

    @Column(nullable = false)
    private Integer sentenceCount;

    @Column(length = 20)
    private String level;

    @Column(length = 100)
    private String topic;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isPublished = true;
}
