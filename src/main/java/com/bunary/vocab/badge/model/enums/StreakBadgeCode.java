package com.bunary.vocab.badge.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StreakBadgeCode {
    STREAK_3(3, "Khởi đầu", 30, 0),
    STREAK_5(5, "Giữ nhịp", 50, 0),
    STREAK_7(7, "Tuần lễ lửa", 80, 20),
    STREAK_10(10, "Bền bỉ", 100, 0),
    STREAK_14(14, "Hai tuần vàng", 150, 40),
    STREAK_20(20, "Kiên định", 200, 0),
    STREAK_30(30, "Chiến binh tháng", 300, 80),
    STREAK_45(45, "Không bỏ cuộc", 400, 0),
    STREAK_60(60, "Bậc thầy thói quen", 550, 150),
    STREAK_70(70, "Ý chí thép", 650, 0),
    STREAK_80(80, "Huyền thoại", 800, 250);

    private final int targetDays;
    private final String title;
    private final int rewardXp;
    private final int rewardSpark;
}
