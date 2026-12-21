package com.bunary.vocab.wordset.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.wordset.model.WordSetTopic;

public interface WordSetTopicRepository extends JpaRepository<WordSetTopic, Long> {

    List<WordSetTopic> findAllByOwnerIdIsNullOrderBySortOrderAscIdAsc();

    List<WordSetTopic> findAllByOwnerIdIsNotNullAndVisibilityOrderByIdDesc(String visibility);

    List<WordSetTopic> findAllByOwnerIdOrderByIdDesc(UUID ownerId);

    long countByOwnerId(UUID ownerId);
}
