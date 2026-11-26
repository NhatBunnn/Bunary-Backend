package com.bunary.vocab.quest.service.impl;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.repository.LearningSessionRepository;
import com.bunary.vocab.learning.repository.UserWordSetRoadmapProgressRepository;
import com.bunary.vocab.model.enums.ModerationStatusEnum;
import com.bunary.vocab.model.enums.VisibilityEnum;
import com.bunary.vocab.quest.dto.response.QuestsOverviewResDTO;
import com.bunary.vocab.quest.dto.response.QuestsOverviewResDTO.QuestItemDTO;
import com.bunary.vocab.quest.dto.response.QuestsOverviewResDTO.QuestStatsDTO;
import com.bunary.vocab.quest.model.UserQuestClaim;
import com.bunary.vocab.quest.model.enums.QuestCode;
import com.bunary.vocab.quest.model.enums.QuestStatus;
import com.bunary.vocab.quest.model.enums.QuestType;
import com.bunary.vocab.quest.repository.UserQuestClaimRepository;
import com.bunary.vocab.quest.service.IQuestService;
import com.bunary.vocab.repository.WordSetRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.dto.internal.UserStatsParamDTO;
import com.bunary.vocab.user.dto.response.UserStatsResDTO;
import com.bunary.vocab.user.service.IUserStatDailySvc;
import com.bunary.vocab.user.service.IUserStatsSvc;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class QuestService implements IQuestService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final SecurityUtil securityUtil;
    private final UserQuestClaimRepository userQuestClaimRepo;
    private final LearningSessionRepository learningSessionRepo;
    private final UserWordSetRoadmapProgressRepository roadmapProgressRepo;
    private final WordSetRepository wordSetRepo;
    private final IUserStatsSvc userStatsSvc;
    private final IUserStatDailySvc userStatDailySvc;

    @Override
    @Transactional(readOnly = true)
    public QuestsOverviewResDTO getQuestsOverview() {
        UUID userId = securityUtil.getCurrentUserId();
        return buildOverview(userId);
    }

    @Override
    @Transactional
    public QuestsOverviewResDTO claimQuest(QuestCode questCode) {
        UUID userId = securityUtil.getCurrentUserId();
        LocalDate today = LocalDate.now(VN_ZONE);
        String periodKey = resolvePeriodKey(questCode.getType(), today);

        if (userQuestClaimRepo.existsByUserIdAndQuestCodeAndPeriodKey(userId, questCode.name(), periodKey)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã nhận thưởng nhiệm vụ này rồi");
        }

        int progress = calculateProgress(userId, questCode, today);
        if (progress < questCode.getTargetCount()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Nhiệm vụ chưa hoàn thành");
        }

        try {
            userQuestClaimRepo.saveAndFlush(UserQuestClaim.builder()
                    .userId(userId)
                    .questCode(questCode.name())
                    .periodKey(periodKey)
                    .rewardSpark(questCode.getRewardSpark())
                    .rewardXp(questCode.getRewardXp())
                    .claimedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã nhận thưởng nhiệm vụ này rồi");
        }

        UserStatsParamDTO rewardParam = new UserStatsParamDTO();
        rewardParam.setSpark(questCode.getRewardSpark());
        rewardParam.setPoint(questCode.getRewardXp());
        userStatsSvc.adjust(rewardParam);
        userStatDailySvc.adjust(rewardParam);

        return buildOverview(userId);
    }

    private QuestsOverviewResDTO buildOverview(UUID userId) {
        LocalDate today = LocalDate.now(VN_ZONE);
        String dailyKey = resolvePeriodKey(QuestType.DAILY, today);
        String weeklyKey = resolvePeriodKey(QuestType.WEEKLY, today);

        List<UserQuestClaim> claims = userQuestClaimRepo.findByUserIdAndPeriodKeyIn(
                userId, List.of(dailyKey, weeklyKey));
        Set<String> claimedCodes = new HashSet<>();
        for (UserQuestClaim claim : claims) {
            claimedCodes.add(claim.getQuestCode());
        }

        UserStatsResDTO userStats = userStatsSvc.findByCurrentUser();

        QuestStatsDTO statsDTO = QuestStatsDTO.builder()
                .streak(userStats.getStreak())
                .spark(userStats.getSpark())
                .xp(userStats.getPoint())
                .build();

        List<QuestItemDTO> items = new ArrayList<>();
        for (QuestCode code : QuestCode.values()) {
            int rawProgress = calculateProgress(userId, code, today);
            int cappedProgress = Math.min(rawProgress, code.getTargetCount());
            QuestStatus status;
            if (claimedCodes.contains(code.name())) {
                status = QuestStatus.CLAIMED;
                cappedProgress = code.getTargetCount();
            } else if (rawProgress >= code.getTargetCount()) {
                status = QuestStatus.COMPLETED;
            } else {
                status = QuestStatus.IN_PROGRESS;
            }

            items.add(QuestItemDTO.builder()
                    .id(code.getId())
                    .code(code)
                    .type(code.getType())
                    .title(code.getTitle())
                    .description(code.getDescription())
                    .currentProgress(cappedProgress)
                    .targetCount(code.getTargetCount())
                    .rewardSpark(code.getRewardSpark())
                    .rewardXp(code.getRewardXp())
                    .status(status)
                    .build());
        }

        return QuestsOverviewResDTO.builder()
                .stats(statsDTO)
                .quests(items)
                .build();
    }

    private int calculateProgress(UUID userId, QuestCode code, LocalDate today) {
        Instant dayStart = today.atStartOfDay(VN_ZONE).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(VN_ZONE).toInstant();

        LocalDate weekStartDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant weekStart = weekStartDate.atStartOfDay(VN_ZONE).toInstant();
        Instant weekEnd = weekStartDate.plusWeeks(1).atStartOfDay(VN_ZONE).toInstant();

        switch (code) {
            case DAILY_STUDY_WORDSET: {
                long distinctSets = learningSessionRepo.countDistinctWordSetByUserAndPeriod(userId, dayStart, dayEnd);
                return (int) distinctSets;
            }
            case WEEKLY_WARRIOR: {
                long masteredCount = roadmapProgressRepo
                        .countByUserIdAndIsMasteredTrueAndMasteredAtGreaterThanEqualAndMasteredAtLessThan(
                                userId, weekStart, weekEnd);
                return (int) masteredCount;
            }
            case WEEKLY_CONTRIBUTE_WORDSET: {
                long approvedCount = wordSetRepo.countApprovedPublicByUserAndPeriod(
                        userId, VisibilityEnum.PUBLIC, ModerationStatusEnum.APPROVED, weekStart, weekEnd);
                return (int) approvedCount;
            }
            default:
                return 0;
        }
    }

    private String resolvePeriodKey(QuestType type, LocalDate date) {
        if (type == QuestType.DAILY) {
            return date.toString();
        }
        int week = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        int year = date.get(IsoFields.WEEK_BASED_YEAR);
        return String.format("%d-W%02d", year, week);
    }
}
