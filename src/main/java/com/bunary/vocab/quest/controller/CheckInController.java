package com.bunary.vocab.quest.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.quest.dto.response.CheckInOverviewResDTO;
import com.bunary.vocab.quest.service.ICheckInService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/check-in")
@RequiredArgsConstructor
public class CheckInController {

    private final ICheckInService checkInService;

    @GetMapping
    public ResponseEntity<?> getCheckInOverview() {
        CheckInOverviewResDTO result = checkInService.getCheckInOverview();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy thông tin điểm danh thành công")
                .data(result)
                .build());
    }

    @PostMapping
    public ResponseEntity<?> checkInToday() {
        CheckInOverviewResDTO result = checkInService.checkInToday();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Điểm danh thành công")
                .data(result)
                .build());
    }
}

