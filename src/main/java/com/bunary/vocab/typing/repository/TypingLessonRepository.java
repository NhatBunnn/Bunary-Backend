package com.bunary.vocab.typing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.typing.model.TypingLesson;

public interface TypingLessonRepository extends JpaRepository<TypingLesson, Long> {

    Optional<TypingLesson> findByTopicIdAndSlug(Long topicId, String slug);

    Optional<TypingLesson> findBySlugAndTopicIsNull(String slug);

    List<TypingLesson> findAllByTopicIsNullAndVisibilityOrderByIdDesc(String visibility);

    List<TypingLesson> findAllByTopicIsNullAndOwnerIdOrderByIdDesc(UUID ownerId);

    long countByOwnerId(UUID ownerId);
}
