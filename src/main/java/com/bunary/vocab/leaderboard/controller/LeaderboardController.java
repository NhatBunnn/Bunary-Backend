package com.bunary.vocab.leaderboard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.WeeklyResultDTO;
import com.bunary.vocab.leaderboard.service.ILeaderboardService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/leaderboard")
@RequiredArgsConstructor
public class LeaderboardController {

    private final ILeaderboardService leaderboardService;

    @GetMapping
    public ResponseEntity<?> getLeaderboard(
            @RequestParam(defaultValue = "weekly") String scope,
            @RequestParam(defaultValue = "xp") String metric) {
        LeaderboardResDTO result = leaderboardService.getLeaderboard(scope, metric);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy bảng xếp hạng thành công")
                .data(result)
                .build());
    }

    @PostMapping("/claim-reward")
    public ResponseEntity<?> claimWeeklyReward() {
        WeeklyResultDTO result = leaderboardService.claimWeeklyReward();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message(result != null ? "Nhận thưởng tuần thành công" : "Không có phần thưởng chờ nhận")
                .data(result)
                .build());
    }
}
