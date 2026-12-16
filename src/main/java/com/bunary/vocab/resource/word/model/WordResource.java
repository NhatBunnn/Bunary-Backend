package com.bunary.vocab.resource.word.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "word_resources")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String word;

    private String ipa;

    @Column(length = 500)
    private String audio;

    private String partOfSpeech;

    @Column(columnDefinition = "TEXT")
    private String definition;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String meaning;

    @Column(name = "summary_vi", columnDefinition = "TEXT")
    private String summaryVi;

    @Column(name = "cefr_level", length = 10)
    private String cefrLevel;

    @Column(name = "ipa_uk", length = 150)
    private String ipaUk;

    @Column(name = "ipa_us", length = 150)
    private String ipaUs;

    @Column(name = "audio_uk", length = 500)
    private String audioUk;

    @Column(name = "audio_us", length = 500)
    private String audioUs;

    @Column(name = "alt_meanings_json", columnDefinition = "TEXT")
    private String altMeaningsJson;

    @Column(name = "forms_json", columnDefinition = "TEXT")
    private String formsJson;

    @Column(name = "collocations_json", columnDefinition = "TEXT")
    private String collocationsJson;

    @Column(name = "word_family_json", columnDefinition = "TEXT")
    private String wordFamilyJson;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordImageResource> wordResourceImgs;

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordExampleResource> wordResourceExamples;

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordSenseResource> wordResourceSenses;

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordMorphemeRelation> wordResourceMorphemes;
}
