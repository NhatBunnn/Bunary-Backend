package com.bunary.vocab.word.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.word.model.MorphemeResource;
import com.bunary.vocab.word.model.MorphemeType;

public interface MorphemeResourceRepo extends JpaRepository<MorphemeResource, Long> {

    Optional<MorphemeResource> findByTokenAndTypeAndVariant(String token, MorphemeType type, String variant);

    List<MorphemeResource> findByTokenIgnoreCase(String token);

    List<MorphemeResource> findByTypeOrderByTokenAsc(MorphemeType type);
}
