package com.bunary.vocab.collection.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.PathVariable;

import com.bunary.vocab.collection.dto.response.CollectionResDTO;
import com.bunary.vocab.collection.dto.request.CollectionReqDTO;
import com.bunary.vocab.collection.model.Collection;

public interface ICollectionService {
    Collection save(Collection collection);

    CollectionResDTO create(CollectionReqDTO collection);

    Page<CollectionResDTO> findAllWithUser(Pageable pageable);

    Page<CollectionResDTO> findAllByCurrentUser(Pageable pageable);

    void addWordSetToCollection(Long collectionId, Long wordSetId);

    CollectionResDTO findById(Long collectionId);

    void removeCollectionAndWordSet(@PathVariable Long collectionId,
            @PathVariable Long wordSetId);

    void removeCollection(@PathVariable Long collectionId);
}
