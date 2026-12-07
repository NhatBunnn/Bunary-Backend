package com.bunary.vocab.pet.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.bunary.vocab.pet.model.PetState;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PetStatusResDTO {

    private UUID userId;
    private String characterKey;
    private String backgroundKey;
    private String name;
    private long hearts;
    private PetState state;
    private String stateLabel;
    private double hoursSinceFed;
    private Instant lastFedAt;
    private boolean owner;
    private List<PetFoodInventoryDTO> foods;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PetFoodInventoryDTO {
        private UUID itemId;
        private String code;
        private String name;
        private String assetKey;
        private int quantity;
        private int restoreHours;
        private int bonusHearts;
    }
}
