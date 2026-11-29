package com.bunary.vocab.post.model;

import java.util.UUID;

import com.bunary.vocab.common.model.base.BaseEntity;
import com.bunary.vocab.media.model.enums.MediaUsageType;
import com.bunary.vocab.media.model.enums.MediaVisibility;
import com.bunary.vocab.media.model.enums.StorageProvider;
import com.bunary.vocab.post.model.enums.MediaTargetType;
import com.bunary.vocab.post.model.enums.MediaType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
    name = "medias",
    indexes = {
        @Index(name = "idx_medias_owner_usage", columnList = "ownerId, usageType"),
        @Index(name = "idx_medias_pending_delete", columnList = "pendingCloudDelete")
    }
)
@Entity
public class Media extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID ownerId;

    private Long targetId;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private MediaTargetType targetType;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private StorageProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private MediaUsageType usageType;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private MediaVisibility visibility = MediaVisibility.PUBLIC;

    @Column(length = 500)
    private String storageKey;

    @Column(length = 1000)
    private String url;

    @Column(length = 100)
    private String mimeType;

    private Long sizeBytes;

    private Integer width;

    private Integer height;

    @Builder.Default
    @Column(nullable = false)
    private boolean pendingCloudDelete = false;
}
