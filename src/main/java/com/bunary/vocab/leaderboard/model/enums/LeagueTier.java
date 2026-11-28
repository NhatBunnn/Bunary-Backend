package com.bunary.vocab.leaderboard.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LeagueTier {
    SILVER("Bạc", 0, 10, false, 0, 0, 0, 300, 200, 100, 0, 0),
    GOLD("Vàng", 1, 10, true, 5, 2, 0, 400, 250, 150, 120, 0),
    PLATINUM("Bạch Kim", 2, 10, true, 15, 8, 3, 500, 350, 200, 200, 1),
    DIAMOND("Kim Cương", 3, 5, true, 25, 15, 5, 600, 400, 200, 250, 3),
    MASTER("Cao Thủ", 4, 0, true, 40, 25, 10, 800, 550, 300, 350, 5);

    private final String displayName;
    private final int order;
    private final int promoSlots;
    private final boolean demotionEnabled;

    private final int rank1Crystal;
    private final int rank2To3Crystal;
    private final int rank4To10Crystal;

    private final int rank1Spark;
    private final int rank2To3Spark;
    private final int rank4To10Spark;

    private final int safeSpark;
    private final int safeCrystal;

    public LeagueTier nextTier() {
        for (LeagueTier tier : values()) {
            if (tier.order == this.order + 1) {
                return tier;
            }
        }
        return this;
    }

    public LeagueTier previousTier() {
        for (LeagueTier tier : values()) {
            if (tier.order == this.order - 1) {
                return tier;
            }
        }
        return this;
    }

    public String getRequirementLabel() {
        return switch (this) {
            case SILVER -> "Khởi đầu";
            case GOLD -> "Top 10 Bạc";
            case PLATINUM -> "Top 10 Vàng";
            case DIAMOND -> "Top 10 Bạch Kim";
            case MASTER -> "Top 5 Kim Cương";
        };
    }

    public int[] calculateReward(int rank, boolean inDemotionZone, int weeklyXp) {
        if (rank == 1) {
            return new int[] { rank1Crystal, rank1Spark };
        }
        if (rank <= 3) {
            return new int[] { rank2To3Crystal, rank2To3Spark };
        }
        if (rank <= 10) {
            return new int[] { rank4To10Crystal, rank4To10Spark };
        }
        if (!inDemotionZone && weeklyXp >= 300) {
            return new int[] { safeCrystal, safeSpark };
        }
        return new int[] { 0, 0 };
    }
}
