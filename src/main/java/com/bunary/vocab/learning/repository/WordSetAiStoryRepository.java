package com.bunary.vocab.learning.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.learning.model.WordSetAiStory;

@Repository
public interface WordSetAiStoryRepository extends JpaRepository<WordSetAiStory, Long>, JpaSpecificationExecutor<WordSetAiStory> {

    List<WordSetAiStory> findByWordSetIdOrderByLikesCountDesc(Long wordSetId);

    Optional<WordSetAiStory> findFirstByWordSetIdOrderByLikesCountDesc(Long wordSetId);
}
