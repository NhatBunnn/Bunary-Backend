package com.bunary.vocab.word.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.word.model.Word;

public interface WordRepository extends JpaRepository<Word, Long> {
    Page<Word> findByWordSetId(Long wordSetId, Pageable pageable);

    List<Word> findByWordSetId(Long wordSetId);

    long countByWordSetId(Long wordSetId);
}

