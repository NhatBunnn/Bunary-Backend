package com.bunary.vocab.leaderboard.service;

import java.util.UUID;

import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.WeeklyResultDTO;

public interface ILeaderboardService {

    LeaderboardResDTO getLeaderboard(String scope, String metric);

    WeeklyResultDTO claimWeeklyReward();

    void onUserStatsUpdated(UUID userId, int addedXp);

    void settleWeeklyLeagues();
}
