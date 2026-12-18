package com.bunary.vocab.typing.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.typing.model.TypingTopic;

public interface TypingTopicRepository extends JpaRepository<TypingTopic, Long> {

    List<TypingTopic> findAllByIsPublishedTrueOrderBySortOrderAscIdAsc();

    List<TypingTopic> findAllByOrderBySortOrderAscIdAsc();

    Optional<TypingTopic> findBySlug(String slug);

    Optional<TypingTopic> findBySlugAndIsPublishedTrue(String slug);

    boolean existsBySlug(String slug);
}
