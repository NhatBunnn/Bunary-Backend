package com.bunary.vocab.ai.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bunary.vocab.ai.dto.request.AutoFillReqDTO;
import com.bunary.vocab.ai.dto.request.BuyAiCreditsReqDTO;
import com.bunary.vocab.ai.dto.request.SuggestWordsReqDTO;
import com.bunary.vocab.ai.dto.response.AiUsageResDTO;
import com.bunary.vocab.ai.dto.response.AutoFillResDTO;
import com.bunary.vocab.ai.dto.response.SuggestWordsResDTO;
import com.bunary.vocab.ai.service.IAiUsageService;
import com.bunary.vocab.dto.SuccessReponseDTO;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final IAiUsageService aiUsageService;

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
        SuggestWordsResDTO result = aiUsageService.suggestWords(req);
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Gợi ý từ thành công")
                        .data(result)
                        .build());
    }
}
