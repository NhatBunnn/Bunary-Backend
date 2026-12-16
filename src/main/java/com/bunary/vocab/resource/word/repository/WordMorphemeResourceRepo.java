package com.bunary.vocab.resource.word.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.resource.word.model.WordMorphemeResource;
import com.bunary.vocab.resource.word.model.WordMorphemeType;

public interface WordMorphemeResourceRepo extends JpaRepository<WordMorphemeResource, Long> {

    Optional<WordMorphemeResource> findByTokenAndTypeAndVariant(String token, WordMorphemeType type, String variant);

    List<WordMorphemeResource> findByTokenIgnoreCase(String token);

    List<WordMorphemeResource> findByTypeOrderByTokenAsc(WordMorphemeType type);
}
