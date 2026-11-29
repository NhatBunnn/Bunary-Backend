package com.bunary.vocab.bunsnap.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.bunsnap.model.BunSnapReply;

public interface BunSnapReplyRepo extends JpaRepository<BunSnapReply, Long> {
    @EntityGraph(attributePaths = {"user"})
    List<BunSnapReply> findBySnapIdInOrderByCreatedAtAsc(Collection<Long> snapIds);
}
