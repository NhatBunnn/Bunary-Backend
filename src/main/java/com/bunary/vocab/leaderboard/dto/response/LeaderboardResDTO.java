package com.bunary.vocab.leaderboard.dto.response;

import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardResDTO {

    private String scope;
    private String metric;
    private boolean unlocked;
    private boolean weeklyJoined;
    private String currentTier;
    private String currentTierName;
    private String nextTierName;
    private int promoSlots;
    private int demotionSlots;
    private long secondsUntilReset;
    private int rankShieldCount;

    private UnlockStatusDTO unlockStatus;
    private WeeklyEntryStatusDTO weeklyEntryStatus;
    private MyPositionDTO myPosition;
    private List<EntryDTO> entries;
    private List<TierInfoDTO> tiers;
    private List<RewardInfoDTO> rewards;
    private WeeklyResultDTO pendingResult;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UnlockStatusDTO {
        private int wordSetsDone;
        private int wordSetsRequired;
        private int streakDone;
        private int streakRequired;
        private int xpDone;
        private int xpRequired;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeeklyEntryStatusDTO {
        private int weeklyXp;
        private int requiredXp;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MyPositionDTO {
        private Integer rank;
        private int totalParticipants;
        private int score;
        private int weeklyXp;
        private int promoThresholdXp;
        private String zone; // PROMOTION, SAFE, DEMOTION, UNRANKED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EntryDTO {
        private UUID userId;
        private String username;
        private String fullName;
        private String initials;
        private String avatar;
        private int level;
        private String title;
        private int xp;
        private int words;
        private int streak;
        private int delta;
        private int rank;
        private boolean isMe;
        private boolean friend;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TierInfoDTO {
        private String id;
        private String name;
        private String requirement;
        private boolean current;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RewardInfoDTO {
        private String rank;
        private int crystal;
        private int spark;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeeklyResultDTO {
        private Long id;
        private String previousTierName;
        private String newTierName;
        private int finalRank;
        private int totalParticipants;
        private int weeklyXp;
        private String outcome; // PROMOTED, SAFE, SHIELDED, DEMOTED
        private int rewardCrystal;
        private int rewardSpark;
    }
}
