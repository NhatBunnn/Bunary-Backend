package com.bunary.vocab.word.model;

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

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordResourceImg> wordResourceImgs;

    @OneToMany(mappedBy = "wordResource", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WordResourceExample> wordResourceExamples;
}
