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
import com.bunary.vocab.quest.dto.response.CheckInOverviewResDTO;
import com.bunary.vocab.quest.dto.response.CheckInOverviewResDTO.DayStatusDTO;
import com.bunary.vocab.quest.dto.response.CheckInOverviewResDTO.MilestoneDTO;
import com.bunary.vocab.quest.model.UserCheckIn;
import com.bunary.vocab.quest.model.UserQuestClaim;
import com.bunary.vocab.quest.repository.UserCheckInRepository;
import com.bunary.vocab.quest.repository.UserQuestClaimRepository;
import com.bunary.vocab.quest.service.ICheckInService;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.dto.internal.UserStatsParamDTO;
import com.bunary.vocab.user.dto.response.UserStatsResDTO;
import com.bunary.vocab.user.service.IUserStatsSvc;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckInService implements ICheckInService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DAILY_REWARD_XP = 5;
    private static final String[] DAY_LABELS = { "T2", "T3", "T4", "T5", "T6", "T7", "CN" };

    @Getter
    @RequiredArgsConstructor
    private enum CheckInMilestone {
        CHECKIN_WEEK_3("CHECKIN_WEEK_3", 3, 5),
        CHECKIN_WEEK_5("CHECKIN_WEEK_5", 5, 10),
        CHECKIN_WEEK_7("CHECKIN_WEEK_7", 7, 15);

        private final String code;
        private final int targetDays;
        private final int rewardSpark;
    }

    private final SecurityUtil securityUtil;
    private final UserCheckInRepository userCheckInRepo;
    private final UserQuestClaimRepository userQuestClaimRepo;
    private final IUserStatsSvc userStatsSvc;

    @Override
    @Transactional(readOnly = true)
    public CheckInOverviewResDTO getCheckInOverview() {
        UUID userId = securityUtil.getCurrentUserId();
        return buildOverview(userId, 0, 0);
    }

    @Override
    @Transactional
    public CheckInOverviewResDTO checkInToday() {
        UUID userId = securityUtil.getCurrentUserId();
        LocalDate today = LocalDate.now(VN_ZONE);

        if (userCheckInRepo.existsByUserIdAndCheckinDate(userId, today)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Hôm nay bạn đã điểm danh rồi");
        }

        try {
            userCheckInRepo.saveAndFlush(UserCheckIn.builder()
                    .userId(userId)
                    .checkinDate(today)
                    .createdAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Hôm nay bạn đã điểm danh rồi");
        }

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        int weeklyCount = userCheckInRepo
                .findByUserIdAndCheckinDateBetweenOrderByCheckinDateAsc(userId, weekStart, weekEnd)
                .size();

        String weeklyKey = resolveWeeklyKey(today);
        int earnedSpark = 0;

        for (CheckInMilestone milestone : CheckInMilestone.values()) {
            if (weeklyCount >= milestone.getTargetDays()
                    && !userQuestClaimRepo.existsByUserIdAndQuestCodeAndPeriodKey(
                            userId, milestone.getCode(), weeklyKey)) {
                try {
                    userQuestClaimRepo.saveAndFlush(UserQuestClaim.builder()
                            .userId(userId)
                            .questCode(milestone.getCode())
                            .periodKey(weeklyKey)
                            .rewardSpark(milestone.getRewardSpark())
                            .rewardXp(0)
                            .claimedAt(Instant.now())
                            .build());
                    earnedSpark += milestone.getRewardSpark();
                } catch (DataIntegrityViolationException ignored) {
                    // Already claimed concurrently
                }
            }
        }

        UserStatsParamDTO rewardParam = new UserStatsParamDTO();
        rewardParam.setPoint(DAILY_REWARD_XP);
        if (earnedSpark > 0) {
            rewardParam.setSpark(earnedSpark);
        }
        userStatsSvc.adjust(rewardParam);

        return buildOverview(userId, DAILY_REWARD_XP, earnedSpark);
    }

    private CheckInOverviewResDTO buildOverview(UUID userId, int earnedXp, int earnedSpark) {
        LocalDate today = LocalDate.now(VN_ZONE);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);

        List<UserCheckIn> weekCheckIns = userCheckInRepo
                .findByUserIdAndCheckinDateBetweenOrderByCheckinDateAsc(userId, weekStart, weekEnd);

        Set<LocalDate> checkedDates = new HashSet<>();
        for (UserCheckIn item : weekCheckIns) {
            checkedDates.add(item.getCheckinDate());
        }

        List<DayStatusDTO> days = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            days.add(DayStatusDTO.builder()
                    .dayLabel(DAY_LABELS[i])
                    .date(date.toString())
                    .checkedIn(checkedDates.contains(date))
                    .today(date.equals(today))
                    .build());
        }

        String weeklyKey = resolveWeeklyKey(today);
        List<UserQuestClaim> claims = userQuestClaimRepo.findByUserIdAndPeriodKeyIn(userId, List.of(weeklyKey));
        Set<String> claimedCodes = new HashSet<>();
        for (UserQuestClaim claim : claims) {
            claimedCodes.add(claim.getQuestCode());
        }

        List<MilestoneDTO> milestones = new ArrayList<>();
        for (CheckInMilestone milestone : CheckInMilestone.values()) {
            milestones.add(MilestoneDTO.builder()
                    .code(milestone.getCode())
                    .targetDays(milestone.getTargetDays())
                    .rewardSpark(milestone.getRewardSpark())
                    .claimed(claimedCodes.contains(milestone.getCode()))
                    .build());
        }

        UserStatsResDTO userStats = userStatsSvc.findByCurrentUser();

        return CheckInOverviewResDTO.builder()
                .checkedInToday(checkedDates.contains(today))
                .weeklyCount(checkedDates.size())
                .dailyRewardXp(DAILY_REWARD_XP)
                .earnedXp(earnedXp)
                .earnedSpark(earnedSpark)
                .currentSpark(userStats.getSpark())
                .currentXp(userStats.getPoint())
                .days(days)
                .milestones(milestones)
                .build();
    }

    private String resolveWeeklyKey(LocalDate date) {
        int week = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        int year = date.get(IsoFields.WEEK_BASED_YEAR);
        return String.format("%d-W%02d", year, week);
    }
}

