package com.bunary.vocab.typing.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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
    name = "typing_lessons",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_tl_topic_slug", columnNames = {"topic_id", "slug"})
    },
    indexes = {
        @Index(name = "idx_tl_topic_group_sort", columnList = "topic_id, levelGroup, sortOrder")
    }
)
public class TypingLesson extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id", nullable = true)
    private TypingTopic topic;

    @Column(nullable = false, length = 120)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String levelGroup = "BEGINNER"; // BEGINNER | INTERMEDIATE | ADVANCED

    @Builder.Default
    @Column(nullable = false, length = 10)
    private String cefrLevel = "A1"; // A1 | A2 | B1 | B2 | C1 | C2

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 1;

    @Builder.Default
    @Column(nullable = false)
    private Integer passAccuracy = 80;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isPublished = true;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String visibility = "SYSTEM"; // SYSTEM | PUBLIC | PRIVATE

    @Builder.Default
    @Column(nullable = false)
    private Double ratingAvg = 0.0;

    @Builder.Default
    @Column(nullable = false)
    private Integer ratingCount = 0;

    @Builder.Default
    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<TypingSentence> sentences = new ArrayList<>();
}
