package com.bunary.vocab.pet.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.pet.model.UserPet;

@Repository
public interface UserPetRepository extends JpaRepository<UserPet, Long> {

    Optional<UserPet> findByUserId(UUID userId);
}
