package com.bunary.vocab.badge.dto.response;

import java.util.List;

import com.bunary.vocab.badge.model.enums.BadgeStatus;
import com.bunary.vocab.badge.model.enums.StreakBadgeCode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreakBadgesResDTO {

    private int currentStreak;
    private int maxStreak;
    private List<StreakBadgeItemDTO> badges;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StreakBadgeItemDTO {
        private StreakBadgeCode code;
        private int targetDays;
        private String title;
        private int rewardXp;
        private int rewardSpark;
        private BadgeStatus status;
    }
}
