package com.bunary.vocab.typing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.typing.model.UserTypingLessonProgress;

public interface UserTypingLessonProgressRepository extends JpaRepository<UserTypingLessonProgress, Long> {

    List<UserTypingLessonProgress> findAllByUserId(UUID userId);

    Optional<UserTypingLessonProgress> findByUserIdAndLessonId(UUID userId, Long lessonId);
}
