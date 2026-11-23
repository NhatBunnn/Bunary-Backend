package com.bunary.vocab.payment.dto.response;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrystalPackageResDTO {
    private Long id;
    private String name;
    private int crystalAmount;
    private Long price;
    private Boolean isActive;
    private Instant createdAt;
}

