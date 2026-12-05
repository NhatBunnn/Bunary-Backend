package com.bunary.vocab.ytlesson.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.ytlesson.model.document.YtLessonTranscript;

@Repository
public interface YtLessonTranscriptRepository extends MongoRepository<YtLessonTranscript, String> {

    Optional<YtLessonTranscript> findByLessonId(Long lessonId);

    void deleteByLessonId(Long lessonId);
}
