package com.bunary.vocab.wordset.repository;

import com.bunary.vocab.wordset.model.WordSetTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WordSetTagRepository extends JpaRepository<WordSetTag, Long> {
}
