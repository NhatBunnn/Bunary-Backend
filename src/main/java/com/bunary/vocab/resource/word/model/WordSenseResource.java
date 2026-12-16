package com.bunary.vocab.resource.word.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "word_sense_resources",
    indexes = {
        @Index(name = "idx_word_resource_senses_word_pos", columnList = "word_resource_id, part_of_speech")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordSenseResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_resource_id", nullable = false)
    private WordResource wordResource;

    @Column(name = "part_of_speech", nullable = false, length = 30)
    private String partOfSpeech;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 1;

    @Column(name = "definition_en", columnDefinition = "TEXT", nullable = false)
    private String definitionEn;

    @Column(name = "definition_vi", columnDefinition = "TEXT")
    private String definitionVi;

    @Column(name = "example_en", columnDefinition = "TEXT")
    private String exampleEn;

    @Column(name = "example_vi", columnDefinition = "TEXT")
    private String exampleVi;

    @Column(name = "synonyms_json", columnDefinition = "TEXT")
    private String synonymsJson;

    @Column(name = "antonyms_json", columnDefinition = "TEXT")
    private String antonymsJson;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
