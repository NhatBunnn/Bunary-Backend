package com.bunary.vocab.pet.service;

import java.util.UUID;

import com.bunary.vocab.pet.dto.response.PetStatusResDTO;

public interface IPetService {

    PetStatusResDTO getPetStatus(UUID targetUserId);

    PetStatusResDTO getMyPetStatus();

    PetStatusResDTO feedPet(UUID itemId);

    PetStatusResDTO petCompanion(UUID targetUserId);
}
