package com.bunary.vocab.typing.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.typing.model.TypingLesson;

public interface TypingLessonRepository extends JpaRepository<TypingLesson, Long> {

    Optional<TypingLesson> findByTopicIdAndSlug(Long topicId, String slug);
}
