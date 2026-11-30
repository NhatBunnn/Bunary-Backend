package com.bunary.vocab.bunsnap.model;

import com.bunary.vocab.common.model.base.BaseEntity;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.post.model.Media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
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
    name = "bun_snaps",
    indexes = {
        @Index(name = "idx_bunsnap_author_created", columnList = "author_id, createdAt")
    }
)
public class BunSnap extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "media_id")
    private Media media;

    @Column(length = 1000, nullable = false)
    private String imageUrl;

    @Column(length = 200)
    private String caption;

    @Column(length = 50)
    private String tag;
}
