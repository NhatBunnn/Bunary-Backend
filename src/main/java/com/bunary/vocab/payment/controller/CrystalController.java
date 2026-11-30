package com.bunary.vocab.payment.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.payment.dto.response.CrystalPackageResDTO;
import com.bunary.vocab.payment.dto.response.CrystalTransactionResDTO;
import com.bunary.vocab.payment.dto.response.PaymentOrderResDTO;
import com.bunary.vocab.payment.service.ICrystalService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/crystal")
@RequiredArgsConstructor
public class CrystalController {

    private final ICrystalService crystalService;

    @GetMapping("/packages")
    public ResponseEntity<?> getPackages() {
        List<CrystalPackageResDTO> result = crystalService.getActivePackages();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @GetMapping("/balance")
    public ResponseEntity<?> getBalance() {
        Long balance = crystalService.getCrystalBalance();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(balance)
                        .build());
    }

    @GetMapping("/transactions")
    public ResponseEntity<?> getTransactions() {
        List<CrystalTransactionResDTO> result = crystalService.getTransactions();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @GetMapping("/orders")
    public ResponseEntity<?> getOrders() {
        List<PaymentOrderResDTO> result = crystalService.getOrders();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }
}
