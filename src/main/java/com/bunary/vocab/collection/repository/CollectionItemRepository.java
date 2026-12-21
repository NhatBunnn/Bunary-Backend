package com.bunary.vocab.collection.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.collection.model.CollectionItem;
import com.bunary.vocab.collection.model.enums.CollectionItemType;

public interface CollectionItemRepository extends JpaRepository<CollectionItem, Long> {

    Page<CollectionItem> findAllByCollection_IdOrderBySortOrderAscIdAsc(Long collectionId, Pageable pageable);

    Page<CollectionItem> findAllByCollection_IdAndItemTypeInOrderBySortOrderAscIdAsc(
            Long collectionId,
            List<CollectionItemType> itemTypes,
            Pageable pageable);

    boolean existsByCollection_IdAndItemTypeAndItemId(Long collectionId, CollectionItemType itemType, Long itemId);

    Optional<CollectionItem> findByCollection_IdAndItemTypeAndItemId(
            Long collectionId,
            CollectionItemType itemType,
            Long itemId);

    Optional<CollectionItem> findByIdAndCollection_Id(Long id, Long collectionId);

    List<CollectionItem> findAllByCollection_IdOrderBySortOrderAscIdAsc(Long collectionId);

    @Query("SELECT COALESCE(MAX(ci.sortOrder), 0) FROM CollectionItem ci WHERE ci.collection.id = :collectionId")
    Integer findMaxSortOrderByCollectionId(@Param("collectionId") Long collectionId);

    @Query("SELECT ci.collection.id FROM CollectionItem ci " +
           "WHERE ci.collection.user.id = :userId AND ci.itemType = :itemType AND ci.itemId = :itemId")
    List<Long> findCollectionIdsByUserIdAndItem(
            @Param("userId") UUID userId,
            @Param("itemType") CollectionItemType itemType,
            @Param("itemId") Long itemId);
}
