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
public class PaymentOrderResDTO {
    private Long id;
    private String orderCode;
    private UUID userId;
    private Long packageId;
    private String packageName;
    private Long amount;
    private int crystalAmount;
    private String status;
    private String gateway;
    private String gatewayTransactionNo;
    private String bankCode;
    private String responseCode;
    private Instant paidAt;
    private Instant createdAt;
}

