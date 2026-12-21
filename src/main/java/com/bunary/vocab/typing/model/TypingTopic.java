package com.bunary.vocab.typing.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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
    name = "typing_topics",
    indexes = {
        @Index(name = "idx_tt_published_sort", columnList = "isPublished, sortOrder")
    }
)
public class TypingTopic extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 150)
    private String titleVi;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Builder.Default
    @Column(nullable = false, length = 50)
    private String iconKey = "plane";

    @Column(length = 250)
    private String beginnerDesc;

    @Column(length = 250)
    private String intermediateDesc;

    @Column(length = 250)
    private String advancedDesc;

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isPublished = true;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String visibility = "SYSTEM"; // SYSTEM | PUBLIC | PRIVATE

    @Builder.Default
    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<TypingLesson> lessons = new ArrayList<>();
}
