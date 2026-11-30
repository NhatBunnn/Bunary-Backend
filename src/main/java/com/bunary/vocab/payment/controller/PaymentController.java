package com.bunary.vocab.payment.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.payment.dto.CreatePaymentRequest;
import com.bunary.vocab.payment.dto.CreatePaymentResponse;
import com.bunary.vocab.payment.model.CrystalPackage;
import com.bunary.vocab.payment.service.PaymentService;
import com.bunary.vocab.security.SecurityUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final SecurityUtil securityUtil;

    /**
     * Lấy danh sách các gói nạp Crystal đang hoạt động
     */
    @GetMapping("/packages")
    public ResponseEntity<?> getPackages() {
        List<CrystalPackage> packages = paymentService.getActivePackages();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Lấy danh sách gói nạp thành công")
                        .data(packages)
                        .build()
        );
    }

    /**
     * Tạo liên kết thanh toán VNPay
     */
    @PostMapping("/create")
    public ResponseEntity<?> createPayment(
            @Valid @RequestBody CreatePaymentRequest request,
            HttpServletRequest httpServletRequest
    ) {
        UUID userId = securityUtil.getCurrentUserId();
        String clientIp = getClientIp(httpServletRequest);

        CreatePaymentResponse response = paymentService.createPayment(userId, request.getPackageId(), clientIp);

        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Tạo link thanh toán thành công")
                        .data(response)
                        .build()
        );
    }

    /**
     * Lấy IP thực của client hỗ trợ reverse proxy (ngrok, nginx, load balancer)
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return (ip != null && !ip.isEmpty()) ? ip : "127.0.0.1";
    }
}
