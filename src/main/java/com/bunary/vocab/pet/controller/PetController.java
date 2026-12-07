package com.bunary.vocab.pet.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.pet.dto.request.FeedPetReqDTO;
import com.bunary.vocab.pet.dto.response.PetStatusResDTO;
import com.bunary.vocab.pet.service.IPetService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/pet")
@RequiredArgsConstructor
public class PetController {

    private final IPetService petService;

    @GetMapping("/me")
    public ResponseEntity<?> getMyPet() {
        PetStatusResDTO result = petService.getMyPetStatus();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy trạng thái thú cưng thành công")
                .data(result)
                .build());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> getUserPet(@PathVariable UUID userId) {
        PetStatusResDTO result = petService.getPetStatus(userId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy trạng thái thú cưng thành công")
                .data(result)
                .build());
    }

    @PostMapping("/feed")
    public ResponseEntity<?> feedPet(@Valid @RequestBody FeedPetReqDTO req) {
        PetStatusResDTO result = petService.feedPet(req.getItemId());
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Cho thú cưng ăn thành công")
                .data(result)
                .build());
    }

    @PostMapping("/{userId}/pet")
    public ResponseEntity<?> petCompanion(@PathVariable UUID userId) {
        PetStatusResDTO result = petService.petCompanion(userId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Xoa đầu thú cưng thành công")
                .data(result)
                .build());
    }
}
