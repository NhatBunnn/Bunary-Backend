package com.bunary.vocab.bunsnap.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.bunsnap.model.BunSnapReaction;

public interface BunSnapReactionRepo extends JpaRepository<BunSnapReaction, Long> {
    @EntityGraph(attributePaths = {"user"})
    List<BunSnapReaction> findBySnapIdIn(Collection<Long> snapIds);

    Optional<BunSnapReaction> findBySnapIdAndUserId(Long snapId, UUID userId);
}
