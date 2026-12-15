package com.bunary.vocab.word.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.word.model.WordResourceSense;

public interface WordResourceSenseRepo extends JpaRepository<WordResourceSense, Long> {

    List<WordResourceSense> findByWordResourceIdOrderByPartOfSpeechAscSortOrderAsc(Long wordResourceId);

    void deleteByWordResourceId(Long wordResourceId);
}
