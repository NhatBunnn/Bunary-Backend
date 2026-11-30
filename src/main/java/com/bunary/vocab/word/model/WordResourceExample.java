package com.bunary.vocab.word.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "word_resource_examples")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordResourceExample {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_resource_id", nullable = false)
    private WordResource wordResource;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String sentence;

    @Column(columnDefinition = "TEXT")
    private String translation;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
