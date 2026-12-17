package com.bunary.vocab.changelog.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.changelog.model.ChangelogRelease;

@Repository
public interface ChangelogReleaseRepository extends JpaRepository<ChangelogRelease, UUID> {

    @EntityGraph(attributePaths = "changes")
    List<ChangelogRelease> findByPublishedTrueOrderByReleaseDateDescCreatedAtDesc();

    @EntityGraph(attributePaths = "changes")
    List<ChangelogRelease> findAllByOrderByReleaseDateDescCreatedAtDesc();

    @Modifying
    @Query("UPDATE ChangelogRelease c SET c.isLatest = false WHERE c.isLatest = true")
    void clearLatestFlags();
}
