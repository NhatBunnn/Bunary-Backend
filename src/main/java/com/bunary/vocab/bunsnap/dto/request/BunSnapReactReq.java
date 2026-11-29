package com.bunary.vocab.bunsnap.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BunSnapReactReq {
    @NotBlank(message = "Emoji không được để trống")
    private String emoji;
}
