package com.bunary.vocab.quest.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckInOverviewResDTO {

    private boolean checkedInToday;
    private int weeklyCount;
    private int dailyRewardXp;
    private int earnedXp;
    private int earnedSpark;
    private int currentSpark;
    private int currentXp;
    private List<DayStatusDTO> days;
    private List<MilestoneDTO> milestones;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DayStatusDTO {
        private String dayLabel;
        private String date;
        private boolean checkedIn;
        private boolean today;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MilestoneDTO {
        private String code;
        private int targetDays;
        private int rewardSpark;
        private boolean claimed;
    }
}

