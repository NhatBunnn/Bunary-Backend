package com.bunary.vocab.resource.youtube.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.resource.youtube.model.document.YoutubeLessonTranscript;

@Repository
public interface YoutubeLessonTranscriptRepository extends MongoRepository<YoutubeLessonTranscript, String> {

    Optional<YoutubeLessonTranscript> findByLessonId(Long lessonId);

    void deleteByLessonId(Long lessonId);
}
