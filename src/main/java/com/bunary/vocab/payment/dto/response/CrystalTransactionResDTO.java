package com.bunary.vocab.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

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
public class CrystalTransactionResDTO {
    private Long id;
    private UUID userId;
    private int amount;
    private Long balanceAfter;
    private String type;
    private String referenceId;
    private String description;
    private Instant createdAt;
}

