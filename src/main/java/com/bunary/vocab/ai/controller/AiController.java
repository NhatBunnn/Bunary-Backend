package com.bunary.vocab.ai.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bunary.vocab.ai.dto.request.AutoFillReqDTO;
import com.bunary.vocab.ai.dto.request.BuyAiCreditsReqDTO;
import com.bunary.vocab.ai.dto.request.SuggestWordsReqDTO;
import com.bunary.vocab.ai.dto.response.AiQueueTicketResponse;
import com.bunary.vocab.ai.dto.response.AiUsageResDTO;
import com.bunary.vocab.ai.dto.response.AutoFillResDTO;
import com.bunary.vocab.ai.model.AiTicketType;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.ai.service.IAiUsageService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final IAiUsageService aiUsageService;
    private final IAiQueueService aiQueueService;
    private final SecurityUtil securityUtil;

    @GetMapping("/usage")
    public ResponseEntity<?> getUsage() {
        AiUsageResDTO result = aiUsageService.getUsage();
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @PostMapping("/buy-credits")
    public ResponseEntity<?> buyCredits(@RequestBody BuyAiCreditsReqDTO req) {
        AiUsageResDTO result = aiUsageService.buyCredits(req.getCredits());
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Mua AI Credits thành công!")
                        .data(result)
                        .build());
    }

    @PostMapping("/autofill")
    public ResponseEntity<?> autoFill(@RequestBody AutoFillReqDTO req) {
        AutoFillResDTO result = aiUsageService.autoFill(req.getTerms());
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Tự động điền hoàn tất")
                        .data(result)
                        .build());
    }

    @PostMapping("/suggest-words")
    public ResponseEntity<?> suggestWords(@RequestBody SuggestWordsReqDTO req) {
        AiQueueTicketResponse ticket = aiQueueService.enqueue(
                securityUtil.getCurrentUserId(),
                AiTicketType.VOCAB_SUGGEST,
                req);
        return ResponseEntity.accepted().body(
                SuccessReponseDTO.builder()
                        .statusCode(202)
                        .message("Đã đưa yêu cầu gợi ý từ vựng vào hàng đợi AI")
                        .data(ticket)
                        .build());
    }
}
