package com.bunary.vocab.payment.controller;

import java.net.URI;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.payment.dto.VNPayIpnResponse;
import com.bunary.vocab.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/payments/vnpay")
@RequiredArgsConstructor
public class PaymentWebhookController {

    private final PaymentService paymentService;

    /**
     * Webhook IPN nhận kết quả thanh toán ngầm từ VNPay Server
     * Trả về trực tiếp JSON dạng {"RspCode": "00", "Message": "Confirm Success"}
     */
    @GetMapping("/ipn")
    public ResponseEntity<VNPayIpnResponse> handleVNPayIpn(@RequestParam Map<String, String> params) {
        log.info("Nhận request IPN từ VNPay: {}", params);
        VNPayIpnResponse response = paymentService.handleVNPayIpn(params);
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint nhận điều hướng trình duyệt sau khi khách hàng thanh toán xong
     * Redirect về giao diện frontend (HTTP 302 Found)
     */
    @GetMapping("/return")
    public ResponseEntity<Void> handleVNPayReturn(@RequestParam Map<String, String> params) {
        log.info("Nhận callback return từ trình duyệt VNPay: {}", params);
        String redirectUrl = paymentService.buildFrontendReturnRedirectUrl(params);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(redirectUrl))
                .build();
    }
}
