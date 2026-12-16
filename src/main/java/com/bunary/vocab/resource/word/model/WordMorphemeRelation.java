package com.bunary.vocab.resource.word.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "word_morpheme_relations",
    indexes = {
        @Index(name = "idx_wrm_word_resource", columnList = "word_resource_id"),
        @Index(name = "idx_wrm_morpheme_resource", columnList = "morpheme_resource_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordMorphemeRelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_resource_id", nullable = false)
    private WordResource wordResource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "morpheme_resource_id")
    private WordMorphemeResource morphemeResource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_word_resource_id")
    private WordResource linkedWordResource;

    @Column(name = "token_text", nullable = false, length = 80)
    private String tokenText;

    @Column(length = 40)
    private String role;

    @Column(nullable = false)
    private Integer position;
}
