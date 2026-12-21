package com.bunary.vocab.collection.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.collection.dto.request.CollectionItemReqDTO;
import com.bunary.vocab.collection.dto.request.CollectionReqDTO;
import com.bunary.vocab.collection.dto.response.CollectionItemResDTO;
import com.bunary.vocab.collection.dto.response.CollectionResDTO;
import com.bunary.vocab.collection.model.Collection;
import com.bunary.vocab.collection.model.enums.CollectionItemType;

public interface ICollectionService {
    Collection save(Collection collection);

    CollectionResDTO create(CollectionReqDTO collection);

    Page<CollectionResDTO> findAllWithUser(Pageable pageable);

    Page<CollectionResDTO> findAllByCurrentUser(Pageable pageable);

    void addWordSetToCollection(Long collectionId, Long wordSetId);

    CollectionResDTO findById(Long collectionId);

    void removeCollectionAndWordSet(Long collectionId, Long wordSetId);

    void removeCollection(Long collectionId);

    CollectionItemResDTO addItem(Long collectionId, CollectionItemReqDTO request);

    void removeItemById(Long collectionId, Long collectionItemId);

    void removeItem(Long collectionId, CollectionItemType itemType, Long itemId);

    Page<CollectionItemResDTO> getItems(Long collectionId, List<CollectionItemType> types, Pageable pageable);

    List<Long> getMyMembershipCollectionIds(CollectionItemType itemType, Long itemId);
}
