package com.bunary.vocab.resource.word.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "word_morpheme_resources",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_morpheme_token_type_variant",
            columnNames = {"token", "type", "variant"}
        )
    },
    indexes = {
        @Index(name = "idx_morpheme_token", columnList = "token")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WordMorphemeResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WordMorphemeType type;

    @Column(nullable = false, length = 80)
    @Builder.Default
    private String variant = "";

    @Column(columnDefinition = "TEXT")
    private String note;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
