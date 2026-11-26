package com.bunary.vocab.quest.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QuestCode {
    DAILY_STUDY_WORDSET(
            1L,
            QuestType.DAILY,
            "Học 2 bộ từ vựng",
            "Hoàn thành 2 phiên học hoặc ôn tập bộ từ vựng bất kỳ trong ngày.",
            2,
            25,
            75),
    WEEKLY_WARRIOR(
            2L,
            QuestType.WEEKLY,
            "Chiến binh tuần",
            "Chinh phục tổng cộng 2 bộ từ vựng trong tuần này.",
            2,
            50,
            150),
    WEEKLY_CONTRIBUTE_WORDSET(
            3L,
            QuestType.WEEKLY,
            "Đóng góp cộng đồng",
            "Tạo 1 bộ từ vựng mới và vượt qua hệ thống kiểm duyệt trong tuần.",
            1,
            100,
            300);

    private final Long id;
    private final QuestType type;
    private final String title;
    private final String description;
    private final int targetCount;
    private final int rewardSpark;
    private final int rewardXp;
}
