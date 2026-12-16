package com.bunary.vocab.resource.word.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.resource.word.model.WordSenseResource;

public interface WordSenseResourceRepo extends JpaRepository<WordSenseResource, Long> {

    List<WordSenseResource> findByWordResourceIdOrderByPartOfSpeechAscSortOrderAsc(Long wordResourceId);

    void deleteByWordResourceId(Long wordResourceId);
}
