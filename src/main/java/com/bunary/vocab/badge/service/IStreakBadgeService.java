package com.bunary.vocab.badge.service;

import com.bunary.vocab.badge.dto.response.StreakBadgesResDTO;
import com.bunary.vocab.badge.model.enums.StreakBadgeCode;

public interface IStreakBadgeService {

    StreakBadgesResDTO getStreakBadges();

    StreakBadgesResDTO claimStreakBadge(StreakBadgeCode badgeCode);
}
