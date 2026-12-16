package com.bunary.vocab.resource.word.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "word_image_resources")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordImageResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "word_resource_id", nullable = false)
    private WordResource wordResource;

    @Builder.Default
    @Column(nullable = false)
    private String mediaType = "IMAGE";

    @Column(nullable = false, length = 500)
    private String url;

    @Builder.Default
    @Column(name = "is_primary")
    private Boolean isPrimary = false;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
