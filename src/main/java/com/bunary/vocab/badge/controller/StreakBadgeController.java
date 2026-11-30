package com.bunary.vocab.badge.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.badge.dto.response.StreakBadgesResDTO;
import com.bunary.vocab.badge.model.enums.StreakBadgeCode;
import com.bunary.vocab.badge.service.IStreakBadgeService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/badges/streak")
@RequiredArgsConstructor
public class StreakBadgeController {

    private final IStreakBadgeService streakBadgeService;

    @GetMapping
    public ResponseEntity<?> getStreakBadges() {
        StreakBadgesResDTO result = streakBadgeService.getStreakBadges();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy danh sách huy hiệu Streak thành công")
                .data(result)
                .build());
    }

    @PostMapping("/{code}/claim")
    public ResponseEntity<?> claimStreakBadge(@PathVariable StreakBadgeCode code) {
        StreakBadgesResDTO result = streakBadgeService.claimStreakBadge(code);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Nhận thưởng huy hiệu thành công")
                .data(result)
                .build());
    }
}
