package com.bunary.vocab.word.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.word.model.WordResourceMorpheme;

public interface WordResourceMorphemeRepo extends JpaRepository<WordResourceMorpheme, Long> {

    List<WordResourceMorpheme> findByWordResourceIdOrderByPositionAsc(Long wordResourceId);

    List<WordResourceMorpheme> findByMorphemeResourceId(Long morphemeResourceId);

    List<WordResourceMorpheme> findByLinkedWordResourceId(Long linkedWordResourceId);

    void deleteByWordResourceId(Long wordResourceId);
}
