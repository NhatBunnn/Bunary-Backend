package com.bunary.vocab.ytlesson.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.ytlesson.model.entity.YtLesson;

@Repository
public interface YtLessonRepository extends JpaRepository<YtLesson, Long> {

    Optional<YtLesson> findByYoutubeId(String youtubeId);

    @Query("""
        SELECT l FROM YtLesson l
        WHERE l.isPublished = true
          AND (:level IS NULL OR :level = '' OR l.level = :level)
          AND (:topic IS NULL OR :topic = '' OR l.topic = :topic)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(l.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(l.channelName) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<YtLesson> searchPublished(
            @Param("keyword") String keyword,
            @Param("level") String level,
            @Param("topic") String topic,
            Pageable pageable);
}
