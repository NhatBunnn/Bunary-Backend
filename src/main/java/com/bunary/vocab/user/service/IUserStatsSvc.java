package com.bunary.vocab.user.service;

import java.util.UUID;

import com.bunary.vocab.user.dto.internal.UserStatsParamDTO;
import com.bunary.vocab.user.dto.response.UserStatsResDTO;

public interface IUserStatsSvc {

    UserStatsResDTO findByCurrentUser();

    UserStatsResDTO adjust(UserStatsParamDTO param);

    void recordStudyActivity(UUID userId);
}
