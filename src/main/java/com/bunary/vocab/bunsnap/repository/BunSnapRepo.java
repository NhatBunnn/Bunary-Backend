package com.bunary.vocab.bunsnap.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.bunsnap.model.BunSnap;
import com.bunary.vocab.common.model.enums.StatusEnum;

public interface BunSnapRepo extends JpaRepository<BunSnap, Long> {

    @EntityGraph(attributePaths = {"author"})
    @Query("""
            SELECT s FROM BunSnap s
            WHERE s.status = :status
            ORDER BY s.createdAt DESC
            """)
    Page<BunSnap> findPublicFeed(
            @Param("status") StatusEnum status,
            Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    @Query("""
            SELECT s FROM BunSnap s
            WHERE s.author.id IN :authorIds
              AND s.status = :status
            ORDER BY s.createdAt DESC
            """)
    Page<BunSnap> findFeedByAuthors(
            @Param("authorIds") Collection<UUID> authorIds,
            @Param("status") StatusEnum status,
            Pageable pageable);

    Optional<BunSnap> findTopByAuthorIdAndStatusOrderByCreatedAtDesc(UUID authorId, StatusEnum status);

    Optional<BunSnap> findByIdAndStatus(Long id, StatusEnum status);
}
