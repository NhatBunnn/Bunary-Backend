package com.bunary.vocab.pet.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeedPetReqDTO {

    @NotNull(message = "Thiếu mã vật phẩm thức ăn")
    private UUID itemId;
}
