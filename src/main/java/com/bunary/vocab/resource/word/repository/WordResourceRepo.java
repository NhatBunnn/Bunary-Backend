package com.bunary.vocab.resource.word.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bunary.vocab.resource.word.model.WordResource;

public interface WordResourceRepo extends JpaRepository<WordResource, Long> {

    @Query("SELECT DISTINCT wr FROM WordResource wr WHERE LOWER(wr.word) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<WordResource> search(@Param("keyword") String keyword);

    Optional<WordResource> findByWordIgnoreCase(String word);
}
