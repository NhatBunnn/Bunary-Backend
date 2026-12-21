package com.bunary.vocab.grammar.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.grammar.model.GrammarLesson;

public interface GrammarLessonRepository extends JpaRepository<GrammarLesson, Long> {

    @EntityGraph(attributePaths = { "collection" })
    @Query("SELECT g FROM GrammarLesson g WHERE g.id IN :ids")
    List<GrammarLesson> findAllWithCollectionByIdIn(@Param("ids") List<Long> ids);
}
