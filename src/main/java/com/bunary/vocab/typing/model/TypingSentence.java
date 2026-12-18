package com.bunary.vocab.typing.model;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
    name = "typing_sentences",
    indexes = {
        @Index(name = "idx_ts_lesson_sort", columnList = "lesson_id, sortOrder")
    }
)
public class TypingSentence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private TypingLesson lesson;

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 1;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contentEn;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String meaningVi;

    @Column(columnDefinition = "TEXT")
    private String contextNote;

    @Column(length = 250)
    private String highlightChunk;

    @Column(columnDefinition = "TEXT")
    private String grammarNote;

    @Column(length = 500)
    private String audioUrl;

    @Builder.Default
    @Column(nullable = false)
    private Integer partNumber = 1;

    @Column(length = 150)
    private String partTitle;

    @Column(length = 120)
    private String grammarStt;

    @Column(length = 200)
    private String grammarTitle;

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> alternatives = new ArrayList<>();
}
