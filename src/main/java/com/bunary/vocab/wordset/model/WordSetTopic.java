package com.bunary.vocab.wordset.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
    name = "wordset_topics",
    indexes = {
        @Index(name = "idx_wst_owner_vis", columnList = "owner_id, visibility")
    }
)
public class WordSetTopic extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String visibility = "PRIVATE"; // SYSTEM | PUBLIC | PRIVATE

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Builder.Default
    @OneToMany(mappedBy = "topic", fetch = FetchType.LAZY)
    @OrderBy("id DESC")
    private List<WordSet> wordSets = new ArrayList<>();
}
