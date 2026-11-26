package com.bunary.vocab.quest.service;

import com.bunary.vocab.quest.dto.response.QuestsOverviewResDTO;
import com.bunary.vocab.quest.model.enums.QuestCode;

public interface IQuestService {

    QuestsOverviewResDTO getQuestsOverview();

    QuestsOverviewResDTO claimQuest(QuestCode questCode);
}
