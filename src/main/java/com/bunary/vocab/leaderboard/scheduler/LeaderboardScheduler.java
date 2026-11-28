package com.bunary.vocab.leaderboard.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.bunary.vocab.leaderboard.service.ILeaderboardService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeaderboardScheduler {

    private final ILeaderboardService leaderboardService;

    // Chốt sổ Giải đấu tuần vào 00:00 Thứ Hai hàng tuần (giờ Việt Nam)
    @Scheduled(cron = "0 0 0 ? * MON", zone = "Asia/Ho_Chi_Minh")
    public void settleWeeklyLeaderboard() {
        log.info("Starting weekly leaderboard settlement...");
        leaderboardService.settleWeeklyLeagues();
        log.info("Completed weekly leaderboard settlement.");
    }
}
