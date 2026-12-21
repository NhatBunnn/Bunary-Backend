package com.bunary.vocab.collection.model;

import com.bunary.vocab.collection.model.enums.CollectionItemType;
import com.bunary.vocab.common.model.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
    name = "collection_items",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_collection_item_unique",
            columnNames = { "collection_id", "item_type", "item_id" }
        )
    },
    indexes = {
        @Index(name = "idx_ci_collection_sort", columnList = "collection_id, sort_order, id"),
        @Index(name = "idx_ci_type_id", columnList = "item_type, item_id")
    }
)
public class CollectionItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id", nullable = false)
    private Collection collection;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 40)
    private CollectionItemType itemType;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "snapshot_title", length = 255)
    private String snapshotTitle;

    @Builder.Default
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
