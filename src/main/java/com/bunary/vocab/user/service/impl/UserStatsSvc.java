package com.bunary.vocab.user.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;
import com.bunary.vocab.learning.repository.UserWordProgressRepository;
import com.bunary.vocab.leaderboard.service.ILeaderboardService;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.dto.internal.UserStatsParamDTO;
import com.bunary.vocab.user.dto.response.UserStatsResDTO;
import com.bunary.vocab.user.mapper.UserStatsMapper;
import com.bunary.vocab.user.model.UserStats;
import com.bunary.vocab.user.repository.UserStatsRepo;
import com.bunary.vocab.user.service.IUserStatsSvc;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserStatsSvc implements IUserStatsSvc {
    // Repository
    private final UserStatsRepo userStatsRepo;
    private final WordSetRepository wordSetRepo;
    private final UserWordProgressRepository userWordProgressRepo;

    // Mapper
    private final UserStatsMapper userStatsMapper;

    // util
    private final SecurityUtil securityUtil;
    private final ILeaderboardService leaderboardService;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Override
    @Transactional
    public void recordStudyActivity(UUID userId) {
        if (userId == null) {
            return;
        }
        LocalDate today = LocalDate.now(VN_ZONE);
        UserStats userStats = userStatsRepo.findFirstByUserId(userId)
                .orElseGet(() -> {
                    UserStats created = new UserStats();
                    created.setUserId(userId);
                    return created;
                });

        LocalDate lastStudy = userStats.getLastStudyDate();
        if (today.equals(lastStudy)) {
            return;
        }

        if (lastStudy != null && lastStudy.plusDays(1).equals(today)) {
            userStats.setStreak(userStats.getStreak() + 1);
        } else {
            userStats.setStreak(1);
        }

        if (userStats.getStreak() > userStats.getMax_streak()) {
            userStats.setMax_streak(userStats.getStreak());
        }
        userStats.setLastStudyDate(today);
        userStatsRepo.save(userStats);
        leaderboardService.onUserStatsUpdated(userId, 0);
    }

    @Override
    public UserStatsResDTO adjust(UserStatsParamDTO param) {

        UUID userId = securityUtil.getCurrentUserId();

        UserStats userStats = userStatsRepo.findFirstByUserId(userId)
                .orElse(null);

        if (userStats == null) {
            userStats = new UserStats();
            userStats.setUserId(userId);
        }

        // Learning stats
        userStats.setLearnedWordSetsCount(userStats.getLearnedWordSetsCount() + param.getLearnedWordSetsCount());

        // Points & rewards
        userStats.setPoint(userStats.getPoint() + param.getPoint());
        userStats.setSpark(userStats.getSpark() + param.getSpark());

        // Streak
        // Chưa làm

        userStatsRepo.save(userStats);
        leaderboardService.onUserStatsUpdated(userId, param.getPoint());

        UserStatsResDTO userStatsResDTO = userStatsMapper.toResponseDto(userStats);

        return userStatsResDTO;
    }

    @Override
    public UserStatsResDTO findByCurrentUser() {

        UUID userId = securityUtil.getCurrentUserId();

        UserStats userStats = userStatsRepo.findFirstByUserId(userId)
                .orElseGet(() -> {
                    UserStats empty = new UserStats();
                    empty.setUserId(userId);
                    return empty;
                });

        UserStatsResDTO response = userStatsMapper.toResponseDto(userStats);
        response.setStreak(resolveCurrentStreak(userStats, LocalDate.now(VN_ZONE)));

        Integer wordsetCreatedCount = this.wordSetRepo.findAllByCurrentUserId(userId);
        if (wordsetCreatedCount == null) {
            wordsetCreatedCount = 0;
        }

        LocalDate today = LocalDate.now(VN_ZONE);
        Instant startOfToday = today.atStartOfDay(VN_ZONE).toInstant();
        Instant endOfToday = today.plusDays(1).atStartOfDay(VN_ZONE).toInstant();

        response.setWordsetCreatedCount(wordsetCreatedCount);
        response.setLearnedWordsCount(userWordProgressRepo.countByUserIdAndStatus(userId, MemoryStatusEnum.LEARNED));
        response.setLearningWordsCount(userWordProgressRepo.countByUserIdAndStatus(userId, MemoryStatusEnum.LEARNING));
        response.setUnlearnedWordsCount(userWordProgressRepo.countByUserIdAndStatus(userId, MemoryStatusEnum.UNLEARNED));
        response.setDueReviewCount(userWordProgressRepo.countByUserIdAndNextReviewDateLessThanEqual(userId, today));
        response.setTodayReviewedWordsCount(
                userWordProgressRepo.countByUserIdAndLastReviewedAtGreaterThanEqualAndLastReviewedAtLessThan(
                        userId, startOfToday, endOfToday));

        return response;
    }

    private int resolveCurrentStreak(UserStats userStats, LocalDate today) {
        if (userStats == null || userStats.getLastStudyDate() == null) {
            return 0;
        }
        LocalDate last = userStats.getLastStudyDate();
        if (last.equals(today) || last.plusDays(1).equals(today)) {
            return userStats.getStreak();
        }
        return 0;
    }

}