package com.bunary.vocab.resource.word.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.resource.word.model.WordMorphemeRelation;

public interface WordMorphemeRelationRepo extends JpaRepository<WordMorphemeRelation, Long> {

    List<WordMorphemeRelation> findByWordResourceIdOrderByPositionAsc(Long wordResourceId);

    List<WordMorphemeRelation> findByMorphemeResourceId(Long morphemeResourceId);

    List<WordMorphemeRelation> findByLinkedWordResourceId(Long linkedWordResourceId);

    void deleteByWordResourceId(Long wordResourceId);
}
