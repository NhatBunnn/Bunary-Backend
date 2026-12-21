package com.bunary.vocab.wordset.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;

public interface WordSetRepository extends JpaRepository<WordSet, Long>, JpaSpecificationExecutor<WordSet> {
        WordSet save(WordSet wordSet);

        boolean existsByIdAndUserId(Long id, UUID userId);

        Page<WordSet> findAll(Pageable pageable);

        @EntityGraph(attributePaths = { "user" })
        @Query("SELECT w FROM WordSet w")
        Page<WordSet> findAllWithAuthor(Pageable pageable);

        @EntityGraph(attributePaths = { "user" })
        @Query("SELECT w FROM WordSet w WHERE w.id IN :ids")
        List<WordSet> findAllWithUserByIdIn(@Param("ids") List<Long> ids);

        Page<WordSet> findAllByUserId(UUID userId, Pageable pageable);

        @EntityGraph(attributePaths = { "user", "collections", "wordSetStat" })
        Optional<WordSet> findById(Long id);

        @EntityGraph(attributePaths = { "user", "collections" })
        @Query("SELECT w FROM WordSet w WHERE w.id = :id")
        Optional<WordSet> findByIdWithUserAndCollection(@Param("id") Long id);

        @EntityGraph(attributePaths = { "Words" })
        @Query("SELECT w FROM WordSet w WHERE w.id = :id")
        Optional<WordSet> findByIdWithWords(Long id);

        @EntityGraph(attributePaths = { "Words", "user" })
        @Query("SELECT w FROM WordSet w WHERE w.id = :id")
        Optional<WordSet> findByIdWithWordsAndUser(@Param("id") Long id);

        Page<WordSet> findByCollections_Id(Long collectionId, Pageable pageable);

        @EntityGraph(attributePaths = { "user" })
        @Query("SELECT w FROM WordSet w WHERE w.visibility = :visibilityEnum " +
                        "AND (w.moderationStatus = com.bunary.vocab.wordset.model.enums.ModerationStatusEnum.APPROVED OR w.moderationStatus IS NULL)")
        Page<WordSet> findAllByVisibilityWithUser(VisibilityEnum visibilityEnum, Pageable pageable);

        Page<WordSet> findAll(Specification<WordSet> specification, Pageable pageable);

        @Query("""
                        SELECT COUNT(w.id)
                        FROM Word w
                        WHERE w.id IN :wordIds AND w.wordSet.id = :wordSetId
                        """)
        Long countWordsInWordSet(@Param("wordSetId") Long wordSetId, @Param("wordIds") List<Long> wordIds);

        @Query("""
                        SELECT COUNT(w.id)
                        FROM Word w
                        WHERE w.wordSet.id = :wordSetId
                        """)
        Long countWords(@Param("wordSetId") Long wordSetId);

        @Query("SELECT w FROM WordSet w " +
                        "WHERE w.title LIKE CONCAT('%', :keyword, '%') " +
                        "AND w.visibility = :visibility " +
                        "AND (w.moderationStatus = com.bunary.vocab.wordset.model.enums.ModerationStatusEnum.APPROVED OR w.moderationStatus IS NULL)")
        Page<WordSet> searchWithVisibility(
                        @Param("keyword") String keyword,
                        @Param("visibility") VisibilityEnum visibility,
                        Pageable pageable);

        @EntityGraph(attributePaths = { "user" })
        @Query("SELECT ws FROM WordSet ws WHERE ws.id = :wordSetId")
        Optional<WordSet> findByIdWithUser(@Param("wordSetId") Long wordSetId);

        @Query("""
                        SELECT COUNT(ws.id)
                        FROM WordSet ws
                        WHERE ws.user.id = :userId
                        AND ws.visibility = :visibility
                        AND ws.moderationStatus = :moderationStatus
                        AND ws.createdAt >= :start
                        AND ws.createdAt < :end
                        """)
        long countApprovedPublicByUserAndPeriod(
                        @Param("userId") UUID userId,
                        @Param("visibility") VisibilityEnum visibility,
                        @Param("moderationStatus") ModerationStatusEnum moderationStatus,
                        @Param("start") Instant start,
                        @Param("end") Instant end);

        @Query("""
                        SELECT COUNT(ws.id)
                        FROM WordSet ws
                        WHERE ws.user.id = :userId
                        AND ws.createdAt >= :start
                        AND ws.createdAt < :end
                        """)
        Integer countByUserIdAndPeriod(
                        @Param("userId") UUID userId,
                        @Param("start") Instant start,
                        @Param("end") Instant end);

        @Query("""
                        SELECT ws
                        FROM WordSet ws
                        WHERE ws.user.id = :userId
                        AND ws.createdAt >= :start
                        AND ws.createdAt < :end
                        """)
        List<WordSet> findByUserIdAndPeriod(
                        @Param("userId") UUID userId,
                        @Param("start") Instant start,
                        @Param("end") Instant end);

        @Query("""
                           SELECT COUNT(ws.id)
                           FROM WordSet ws
                           WHERE ws.user.id = :userId
                        """)
        Integer findAllByCurrentUserId(@Param("userId") UUID userId);
}
