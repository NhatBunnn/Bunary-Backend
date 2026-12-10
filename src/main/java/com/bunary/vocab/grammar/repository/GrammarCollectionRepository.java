package com.bunary.vocab.grammar.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.grammar.model.GrammarCollection;

public interface GrammarCollectionRepository extends JpaRepository<GrammarCollection, Long> {

    List<GrammarCollection> findAllByOrderBySortOrderAscSttAsc();

    List<GrammarCollection> findByIsPublishedTrueOrderBySortOrderAscSttAsc();

    Optional<GrammarCollection> findByStt(String stt);

    Optional<GrammarCollection> findBySttAndIsPublishedTrue(String stt);

    boolean existsByStt(String stt);
}
