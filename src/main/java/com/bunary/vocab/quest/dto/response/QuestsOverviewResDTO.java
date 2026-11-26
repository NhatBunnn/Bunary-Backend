package com.bunary.vocab.quest.dto.response;

import java.util.List;

import com.bunary.vocab.quest.model.enums.QuestCode;
import com.bunary.vocab.quest.model.enums.QuestStatus;
import com.bunary.vocab.quest.model.enums.QuestType;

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
public class QuestsOverviewResDTO {

    private QuestStatsDTO stats;
    private List<QuestItemDTO> quests;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QuestStatsDTO {
        private int streak;
        private int spark;
        private int xp;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QuestItemDTO {
        private Long id;
        private QuestCode code;
        private QuestType type;
        private String title;
        private String description;
        private int currentProgress;
        private int targetCount;
        private int rewardSpark;
        private int rewardXp;
        private QuestStatus status;
    }
}
