package com.bunary.vocab.typing.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.typing.model.UserTypingAttempt;

public interface UserTypingAttemptRepository extends JpaRepository<UserTypingAttempt, Long> {

    List<UserTypingAttempt> findTop20ByUserIdOrderByCreatedAtDesc(UUID userId);
}
