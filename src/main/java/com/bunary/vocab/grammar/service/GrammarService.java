package com.bunary.vocab.grammar.service;

import java.util.List;

import com.bunary.vocab.grammar.dto.GrammarCollectionDTO;

public interface GrammarService {

    List<GrammarCollectionDTO> getPublishedCollections();

    GrammarCollectionDTO getPublishedCollectionByStt(String stt);

    List<GrammarCollectionDTO> getAllCollectionsForAdmin();

    GrammarCollectionDTO upsertCollection(String stt, GrammarCollectionDTO dto);

    GrammarCollectionDTO togglePublish(String stt);

    void deleteCollection(String stt);
}
