package com.bunary.vocab.badge.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.badge.dto.response.StreakBadgesResDTO;
import com.bunary.vocab.badge.dto.response.StreakBadgesResDTO.StreakBadgeItemDTO;
import com.bunary.vocab.badge.model.UserBadgeClaim;
import com.bunary.vocab.badge.model.enums.BadgeStatus;
import com.bunary.vocab.badge.model.enums.StreakBadgeCode;
import com.bunary.vocab.badge.repository.UserBadgeClaimRepository;
import com.bunary.vocab.badge.service.IStreakBadgeService;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.dto.internal.UserStatsParamDTO;
import com.bunary.vocab.user.dto.response.UserStatsResDTO;
import com.bunary.vocab.user.service.IUserStatDailySvc;
import com.bunary.vocab.user.service.IUserStatsSvc;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StreakBadgeService implements IStreakBadgeService {

    private final SecurityUtil securityUtil;
    private final UserBadgeClaimRepository userBadgeClaimRepo;
    private final IUserStatsSvc userStatsSvc;
    private final IUserStatDailySvc userStatDailySvc;

    @Override
    @Transactional(readOnly = true)
    public StreakBadgesResDTO getStreakBadges() {
        UUID userId = securityUtil.getCurrentUserId();
        return buildBadgesResponse(userId);
    }

    @Override
    @Transactional
    public StreakBadgesResDTO claimStreakBadge(StreakBadgeCode badgeCode) {
        UUID userId = securityUtil.getCurrentUserId();

        if (userBadgeClaimRepo.existsByUserIdAndBadgeCode(userId, badgeCode)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã nhận thưởng huy hiệu này rồi");
        }

        UserStatsResDTO stats = userStatsSvc.findByCurrentUser();
        int effectiveMaxStreak = Math.max(stats.getStreak(), stats.getMax_streak());
        if (effectiveMaxStreak < badgeCode.getTargetDays()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn chưa đạt mốc Streak để nhận huy hiệu này");
        }

        try {
            userBadgeClaimRepo.saveAndFlush(UserBadgeClaim.builder()
                    .userId(userId)
                    .badgeCode(badgeCode)
                    .rewardXp(badgeCode.getRewardXp())
                    .rewardSpark(badgeCode.getRewardSpark())
                    .claimedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã nhận thưởng huy hiệu này rồi");
        }

        UserStatsParamDTO reward = new UserStatsParamDTO();
        reward.setPoint(badgeCode.getRewardXp());
        reward.setSpark(badgeCode.getRewardSpark());
        userStatsSvc.adjust(reward);
        userStatDailySvc.adjust(reward);

        return buildBadgesResponse(userId);
    }

    private StreakBadgesResDTO buildBadgesResponse(UUID userId) {
        UserStatsResDTO stats = userStatsSvc.findByCurrentUser();
        int currentStreak = stats.getStreak();
        int maxStreak = Math.max(currentStreak, stats.getMax_streak());

        Set<StreakBadgeCode> claimedCodes = new HashSet<>();
        for (UserBadgeClaim claim : userBadgeClaimRepo.findByUserId(userId)) {
            claimedCodes.add(claim.getBadgeCode());
        }

        List<StreakBadgeItemDTO> items = new ArrayList<>();
        for (StreakBadgeCode code : StreakBadgeCode.values()) {
            BadgeStatus status;
            if (claimedCodes.contains(code)) {
                status = BadgeStatus.CLAIMED;
            } else if (maxStreak >= code.getTargetDays()) {
                status = BadgeStatus.UNLOCKED;
            } else {
                status = BadgeStatus.LOCKED;
            }

            items.add(StreakBadgeItemDTO.builder()
                    .code(code)
                    .targetDays(code.getTargetDays())
                    .title(code.getTitle())
                    .rewardXp(code.getRewardXp())
                    .rewardSpark(code.getRewardSpark())
                    .status(status)
                    .build());
        }

        return StreakBadgesResDTO.builder()
                .currentStreak(currentStreak)
                .maxStreak(maxStreak)
                .badges(items)
                .build();
    }
}
