package com.bunary.vocab.grammar.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
    name = "grammar_lessons",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_gl_col_slug", columnNames = {"collection_id", "slug"})
    },
    indexes = {
        @Index(name = "idx_gl_col_sort", columnList = "collection_id, sortOrder")
    }
)
public class GrammarLesson extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id", nullable = false)
    private GrammarCollection collection;

    @Column(nullable = false, length = 100)
    private String slug;

    @Builder.Default
    @Column(nullable = false, length = 10)
    private String orderLabel = "01";

    @Column(length = 100)
    private String groupKey;

    @Column(length = 150)
    private String groupLabel;

    @Column(nullable = false, length = 200)
    private String en;

    @Column(nullable = false, length = 200)
    private String vi;

    @Column(length = 255)
    private String formula;

    @Column(columnDefinition = "TEXT")
    private String intro;

    @Column(columnDefinition = "LONGTEXT")
    private String contentHtml;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<Map<String, Object>> xraySentencesJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<Map<String, Object>> posLegendJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<Map<String, Object>> canonicalExercisesJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<String> enabledModesJson;

    @Builder.Default
    @Column(nullable = false)
    private Integer sortOrder = 0;

    @Builder.Default
    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<GrammarSection> sections = new ArrayList<>();
}
