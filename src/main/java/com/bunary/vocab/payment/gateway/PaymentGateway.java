package com.bunary.vocab.payment.gateway;

import java.util.Map;

import com.bunary.vocab.payment.model.PaymentOrder;

public interface PaymentGateway {

    String createPaymentUrl(PaymentOrder order, String ipAddress);

    boolean verifySignature(Map<String, String> params);
}
