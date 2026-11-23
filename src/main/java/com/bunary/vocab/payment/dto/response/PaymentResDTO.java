package com.bunary.vocab.payment.dto.response;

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
public class PaymentResDTO {
    private String paymentUrl;
    private String orderCode;
    private Long amount;
    private int crystalAmount;
}
