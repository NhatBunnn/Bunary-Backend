package com.bunary.vocab.leaderboard.service.impl;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.EntryDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.MyPositionDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.RewardInfoDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.TierInfoDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.UnlockStatusDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.WeeklyEntryStatusDTO;
import com.bunary.vocab.leaderboard.dto.response.LeaderboardResDTO.WeeklyResultDTO;
import com.bunary.vocab.leaderboard.model.LeagueWeeklyResult;
import com.bunary.vocab.leaderboard.model.UserLeague;
import com.bunary.vocab.leaderboard.model.enums.LeagueTier;
import com.bunary.vocab.leaderboard.repository.LeagueWeeklyResultRepository;
import com.bunary.vocab.leaderboard.repository.UserLeagueRepository;
import com.bunary.vocab.leaderboard.service.ILeaderboardService;
import com.bunary.vocab.learning.repository.UserStatDailyRepo;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.shop.model.UserItem;
import com.bunary.vocab.shop.repository.UserItemRepository;
import com.bunary.vocab.user.model.Friendship;
import com.bunary.vocab.user.model.UserStats;
import com.bunary.vocab.user.repository.FriendshipRepo;
import com.bunary.vocab.user.repository.UserStatsRepo;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LeaderboardService implements ILeaderboardService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String RANK_SHIELD_CODE = "pwr-rank-shield";

    private static final int UNLOCK_WORDSETS = 3;
    private static final int UNLOCK_STREAK = 3;
    private static final int UNLOCK_XP = 250;
    private static final int WEEKLY_ENTRY_XP = 50;

    private final UserLeagueRepository userLeagueRepo;
    private final LeagueWeeklyResultRepository weeklyResultRepo;
    private final UserStatsRepo userStatsRepo;
    private final UserStatDailyRepo userStatDailyRepo;
    private final UserRepository userRepo;
    private final UserItemRepository userItemRepo;
    private final FriendshipRepo friendshipRepo;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public LeaderboardResDTO getLeaderboard(String scope, String metric) {
        String normalizedScope = normalizeScope(scope);
        String normalizedMetric = normalizeMetric(metric);
        UUID currentUserId = securityUtil.getCurrentUserId();

        UserStats myStats = userStatsRepo.findFirstByUserId(currentUserId).orElseGet(() -> {
            UserStats empty = new UserStats();
            empty.setUserId(currentUserId);
            return empty;
        });

        UserLeague myLeague = getOrCreateUserLeague(currentUserId, myStats);
        int shieldCount = getRankShieldCount(currentUserId);
        Set<UUID> friendIds = loadFriendIds(currentUserId);

        List<EntryDTO> entries = buildEntries(normalizedScope, normalizedMetric, currentUserId, myLeague, friendIds);
        int totalParticipants = entries.size();
        LeagueTier tier = myLeague.getCurrentTier();

        int effectivePromoSlots = calculatePromoSlots(tier, totalParticipants);
        int effectiveDemotionSlots = calculateDemotionSlots(tier, totalParticipants);

        EntryDTO myEntry = entries.stream().filter(EntryDTO::isMe).findFirst().orElse(null);
        Integer myRank = myEntry != null ? myEntry.getRank() : null;

        int promoThresholdXp = 0;
        if ("weekly".equals(normalizedScope) && effectivePromoSlots > 0 && !entries.isEmpty()) {
            int idx = Math.min(effectivePromoSlots - 1, entries.size() - 1);
            promoThresholdXp = entries.get(idx).getXp();
        }

        String zone = resolveZone(normalizedScope, myRank, totalParticipants, effectivePromoSlots,
                effectiveDemotionSlots, myLeague);

        int myScore = myEntry != null ? extractMetricScore(myEntry, normalizedMetric)
                : ("weekly".equals(normalizedScope) ? myLeague.getWeeklyXp() : myStats.getPoint());

        WeeklyResultDTO pendingResult = weeklyResultRepo
                .findFirstByUserIdAndClaimedFalseOrderByCreatedAtDesc(currentUserId)
                .map(this::toWeeklyResultDTO)
                .orElse(null);

        return LeaderboardResDTO.builder()
                .scope(normalizedScope)
                .metric(normalizedMetric)
                .unlocked(myLeague.isUnlocked())
                .weeklyJoined(myLeague.isWeeklyJoined())
                .currentTier(tier.name())
                .currentTierName(tier.getDisplayName())
                .nextTierName(tier == LeagueTier.MASTER ? null : tier.nextTier().getDisplayName())
                .promoSlots(effectivePromoSlots)
                .demotionSlots(effectiveDemotionSlots)
                .secondsUntilReset(calculateSecondsUntilReset())
                .rankShieldCount(shieldCount)
                .unlockStatus(UnlockStatusDTO.builder()
                        .wordSetsDone(myStats.getLearnedWordSetsCount())
                        .wordSetsRequired(UNLOCK_WORDSETS)
                        .streakDone(Math.max(myStats.getStreak(), myStats.getMax_streak()))
                        .streakRequired(UNLOCK_STREAK)
                        .xpDone(myStats.getPoint())
                        .xpRequired(UNLOCK_XP)
                        .build())
                .weeklyEntryStatus(WeeklyEntryStatusDTO.builder()
                        .weeklyXp(myLeague.getWeeklyXp())
                        .requiredXp(WEEKLY_ENTRY_XP)
                        .build())
                .myPosition(MyPositionDTO.builder()
                        .rank(myRank)
                        .totalParticipants(totalParticipants)
                        .score(myScore)
                        .weeklyXp(myLeague.getWeeklyXp())
                        .promoThresholdXp(promoThresholdXp)
                        .zone(zone)
                        .build())
                .entries(entries)
                .tiers(buildTierList(tier))
                .rewards(buildRewardList(tier))
                .pendingResult(pendingResult)
                .build();
    }

    @Override
    @Transactional
    public WeeklyResultDTO claimWeeklyReward() {
        UUID currentUserId = securityUtil.getCurrentUserId();
        LeagueWeeklyResult result = weeklyResultRepo
                .findFirstByUserIdAndClaimedFalseOrderByCreatedAtDesc(currentUserId)
                .orElse(null);

        if (result == null) {
            return null;
        }

        if (result.getRewardCrystal() > 0) {
            User user = userRepo.findById(currentUserId).orElse(null);
            if (user != null) {
                long currentCrystal = user.getCrystalBalance() != null ? user.getCrystalBalance() : 0L;
                user.setCrystalBalance(currentCrystal + result.getRewardCrystal());
                userRepo.save(user);
            }
        }

        if (result.getRewardSpark() > 0) {
            UserStats stats = userStatsRepo.findFirstByUserId(currentUserId).orElseGet(() -> {
                UserStats empty = new UserStats();
                empty.setUserId(currentUserId);
                return empty;
            });
            stats.setSpark(stats.getSpark() + result.getRewardSpark());
            userStatsRepo.save(stats);
        }

        result.setClaimed(true);
        weeklyResultRepo.save(result);
        return toWeeklyResultDTO(result);
    }

    @Override
    @Transactional
    public void onUserStatsUpdated(UUID userId, int addedXp) {
        UserStats stats = userStatsRepo.findFirstByUserId(userId).orElse(null);
        if (stats == null) {
            return;
        }

        UserLeague league = getOrCreateUserLeague(userId, stats);
        boolean wasUnlocked = league.isUnlocked();
        syncUnlockStatus(league, stats);

        if (league.isUnlocked() && addedXp > 0) {
            // Only add weeklyXp once unlocked (if unlocked in this same call, count addedXp)
            if (wasUnlocked || league.isUnlocked()) {
                league.setWeeklyXp(league.getWeeklyXp() + addedXp);
            }
            if (league.getWeeklyXp() >= WEEKLY_ENTRY_XP) {
                league.setWeeklyJoined(true);
            }
        }

        userLeagueRepo.save(league);
    }

    @Override
    @Transactional
    public void settleWeeklyLeagues() {
        LocalDate weekStart = LocalDate.now(VN_ZONE).minusWeeks(1)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        for (LeagueTier tier : LeagueTier.values()) {
            List<UserLeague> participants = userLeagueRepo
                    .findByUnlockedTrueAndWeeklyJoinedTrueAndCurrentTierOrderByWeeklyXpDesc(tier);

            int total = participants.size();
            int promoSlots = calculatePromoSlots(tier, total);
            int demotionSlots = calculateDemotionSlots(tier, total);

            for (int i = 0; i < total; i++) {
                UserLeague ul = participants.get(i);
                int rank = i + 1;
                boolean promoted = promoSlots > 0 && rank <= promoSlots;
                boolean inDemotionZone = demotionSlots > 0 && rank > (total - demotionSlots);

                LeagueTier newTier = tier;
                String outcome = "SAFE";

                if (inDemotionZone) {
                    if (consumeRankShield(ul.getUserId())) {
                        outcome = "SHIELDED";
                    } else {
                        outcome = "DEMOTED";
                        newTier = tier.previousTier();
                    }
                } else if (promoted) {
                    outcome = "PROMOTED";
                    newTier = tier.nextTier();
                }

                int[] reward = tier.calculateReward(rank, inDemotionZone, ul.getWeeklyXp());
                LeagueWeeklyResult result = LeagueWeeklyResult.builder()
                        .userId(ul.getUserId())
                        .weekStartDate(weekStart)
                        .previousTier(tier)
                        .newTier(newTier)
                        .finalRank(rank)
                        .totalParticipants(total)
                        .weeklyXp(ul.getWeeklyXp())
                        .outcome(outcome)
                        .rewardCrystal(reward[0])
                        .rewardSpark(reward[1])
                        .claimed(false)
                        .build();
                weeklyResultRepo.save(result);

                ul.setLastRank(rank);
                ul.setCurrentTier(newTier);
                ul.setWeeklyXp(0);
                ul.setWeeklyJoined(false);
                userLeagueRepo.save(ul);
            }
        }

        // Handle unlocked users who did not earn >= 50 XP during the week
        List<UserLeague> allUnlocked = userLeagueRepo.findByUnlockedTrue();
        for (UserLeague ul : allUnlocked) {
            if (ul.getWeeklyXp() == 0 && !ul.isWeeklyJoined()) {
                continue;
            }
            if (!ul.isWeeklyJoined()) {
                LeagueTier tier = ul.getCurrentTier();
                if (tier.isDemotionEnabled()) {
                    LeagueTier newTier = tier;
                    String outcome;
                    if (consumeRankShield(ul.getUserId())) {
                        outcome = "SHIELDED";
                    } else {
                        outcome = "DEMOTED";
                        newTier = tier.previousTier();
                    }
                    weeklyResultRepo.save(LeagueWeeklyResult.builder()
                            .userId(ul.getUserId())
                            .weekStartDate(weekStart)
                            .previousTier(tier)
                            .newTier(newTier)
                            .finalRank(0)
                            .totalParticipants(0)
                            .weeklyXp(ul.getWeeklyXp())
                            .outcome(outcome)
                            .rewardCrystal(0)
                            .rewardSpark(0)
                            .claimed(false)
                            .build());
                    ul.setCurrentTier(newTier);
                }
                ul.setWeeklyXp(0);
                ul.setWeeklyJoined(false);
                userLeagueRepo.save(ul);
            }
        }
    }

    private UserLeague getOrCreateUserLeague(UUID userId, UserStats stats) {
        return userLeagueRepo.findByUserId(userId).orElseGet(() -> {
            UserLeague created = UserLeague.builder()
                    .userId(userId)
                    .currentTier(LeagueTier.SILVER)
                    .unlocked(meetsUnlockCriteria(stats))
                    .weeklyXp(0)
                    .weeklyJoined(false)
                    .build();
            return userLeagueRepo.save(created);
        });
    }

    private void syncUnlockStatus(UserLeague league, UserStats stats) {
        if (!league.isUnlocked() && meetsUnlockCriteria(stats)) {
            league.setUnlocked(true);
        }
    }

    private boolean meetsUnlockCriteria(UserStats stats) {
        int bestStreak = Math.max(stats.getStreak(), stats.getMax_streak());
        return stats.getLearnedWordSetsCount() >= UNLOCK_WORDSETS
                && bestStreak >= UNLOCK_STREAK
                && stats.getPoint() >= UNLOCK_XP;
    }

    private List<EntryDTO> buildEntries(String scope, String metric, UUID currentUserId,
            UserLeague myLeague, Set<UUID> friendIds) {
        List<EntryDTO> rawEntries = new ArrayList<>();

        if ("weekly".equals(scope)) {
            List<UserLeague> group = userLeagueRepo
                    .findByUnlockedTrueAndWeeklyJoinedTrueAndCurrentTierOrderByWeeklyXpDesc(myLeague.getCurrentTier());

            Map<UUID, User> userMap = loadUsersMap(group.stream().map(UserLeague::getUserId).toList());
            Map<UUID, UserStats> statsMap = loadStatsMap(group.stream().map(UserLeague::getUserId).toList());

            for (UserLeague ul : group) {
                User u = userMap.get(ul.getUserId());
                if (u == null) {
                    continue;
                }
                UserStats st = statsMap.get(ul.getUserId());
                int totalXp = st != null ? st.getPoint() : 0;
                int level = calculateLevel(totalXp);
                rawEntries.add(EntryDTO.builder()
                        .userId(u.getId())
                        .username(u.getUsername())
                        .fullName(resolveDisplayName(u))
                        .initials(buildInitials(resolveDisplayName(u)))
                        .avatar(u.getAvatar())
                        .level(level)
                        .title(resolveTitle(level))
                        .xp(ul.getWeeklyXp())
                        .words(st != null ? st.getLearnedWordSetsCount() : 0)
                        .streak(st != null ? st.getStreak() : 0)
                        .delta(0)
                        .isMe(u.getId().equals(currentUserId))
                        .friend(friendIds.contains(u.getId()))
                        .build());
            }
        } else if ("monthly".equals(scope)) {
            ZonedDateTime now = ZonedDateTime.now(VN_ZONE);
            Instant monthStart = now.withDayOfMonth(1).toLocalDate().atStartOfDay(VN_ZONE).toInstant();
            Instant monthEnd = now.plusMonths(1).withDayOfMonth(1).toLocalDate().atStartOfDay(VN_ZONE).toInstant();

            List<Object[]> rows = userStatDailyRepo.sumMonthlyStatsByUser(monthStart, monthEnd);
            List<UUID> userIds = rows.stream().map(r -> (UUID) r[0]).toList();
            Map<UUID, User> userMap = loadUsersMap(userIds);
            Map<UUID, UserStats> statsMap = loadStatsMap(userIds);

            for (Object[] row : rows) {
                UUID uid = (UUID) row[0];
                int monthXp = row[1] != null ? ((Number) row[1]).intValue() : 0;
                int monthWords = row[2] != null ? ((Number) row[2]).intValue() : 0;
                User u = userMap.get(uid);
                if (u == null) {
                    continue;
                }
                UserStats st = statsMap.get(uid);
                int level = calculateLevel(st != null ? st.getPoint() : monthXp);
                rawEntries.add(EntryDTO.builder()
                        .userId(uid)
                        .username(u.getUsername())
                        .fullName(resolveDisplayName(u))
                        .initials(buildInitials(resolveDisplayName(u)))
                        .avatar(u.getAvatar())
                        .level(level)
                        .title(resolveTitle(level))
                        .xp(monthXp)
                        .words(monthWords)
                        .streak(st != null ? st.getStreak() : 0)
                        .delta(0)
                        .isMe(uid.equals(currentUserId))
                        .friend(friendIds.contains(uid))
                        .build());
            }
        } else {
            List<UserStats> allStats = userStatsRepo.findAll();
            if ("friends".equals(scope)) {
                Set<UUID> allowed = new HashSet<>(friendIds);
                allowed.add(currentUserId);
                allStats = allStats.stream()
                        .filter(s -> s.getUserId() != null && allowed.contains(s.getUserId()))
                        .toList();
            }

            List<UUID> userIds = allStats.stream().map(UserStats::getUserId).toList();
            Map<UUID, User> userMap = loadUsersMap(userIds);

            for (UserStats st : allStats) {
                User u = userMap.get(st.getUserId());
                if (u == null) {
                    continue;
                }
                int level = calculateLevel(st.getPoint());
                rawEntries.add(EntryDTO.builder()
                        .userId(u.getId())
                        .username(u.getUsername())
                        .fullName(resolveDisplayName(u))
                        .initials(buildInitials(resolveDisplayName(u)))
                        .avatar(u.getAvatar())
                        .level(level)
                        .title(resolveTitle(level))
                        .xp(st.getPoint())
                        .words(st.getLearnedWordSetsCount())
                        .streak(st.getStreak())
                        .delta(0)
                        .isMe(u.getId().equals(currentUserId))
                        .friend(friendIds.contains(u.getId()))
                        .build());
            }
        }

        Comparator<EntryDTO> comparator = switch (metric) {
            case "words" -> Comparator.comparingInt(EntryDTO::getWords).reversed();
            case "streak" -> Comparator.comparingInt(EntryDTO::getStreak).reversed();
            default -> Comparator.comparingInt(EntryDTO::getXp).reversed();
        };

        rawEntries.sort(comparator.thenComparing(EntryDTO::getFullName));
        for (int i = 0; i < rawEntries.size(); i++) {
            rawEntries.get(i).setRank(i + 1);
        }
        return rawEntries;
    }

    private int calculatePromoSlots(LeagueTier tier, int total) {
        if (tier.getPromoSlots() == 0 || total <= 1) {
            return 0;
        }
        if (total < 10) {
            return Math.min(tier.getPromoSlots(), Math.max(1, total / 2));
        }
        return Math.min(tier.getPromoSlots(), total);
    }

    private int calculateDemotionSlots(LeagueTier tier, int total) {
        if (!tier.isDemotionEnabled() || total < 6) {
            return 0;
        }
        return Math.min(5, Math.max(1, total / 5));
    }

    private String resolveZone(String scope, Integer rank, int total, int promoSlots, int demotionSlots,
            UserLeague league) {
        if (!"weekly".equals(scope) || !league.isUnlocked() || !league.isWeeklyJoined() || rank == null) {
            return "UNRANKED";
        }
        if (promoSlots > 0 && rank <= promoSlots) {
            return "PROMOTION";
        }
        if (demotionSlots > 0 && rank > (total - demotionSlots)) {
            return "DEMOTION";
        }
        return "SAFE";
    }

    private boolean consumeRankShield(UUID userId) {
        UserItem shield = userItemRepo.findByUserIdAndShopItem_Code(userId, RANK_SHIELD_CODE).orElse(null);
        if (shield == null || shield.getQuantity() <= 0) {
            return false;
        }
        if (shield.getQuantity() == 1) {
            userItemRepo.delete(shield);
        } else {
            shield.setQuantity(shield.getQuantity() - 1);
            userItemRepo.save(shield);
        }
        return true;
    }

    private int getRankShieldCount(UUID userId) {
        return userItemRepo.findByUserIdAndShopItem_Code(userId, RANK_SHIELD_CODE)
                .map(UserItem::getQuantity)
                .orElse(0);
    }

    private Set<UUID> loadFriendIds(UUID userId) {
        List<Friendship> friendships = friendshipRepo
                .findMyFriends(userId, null, PageRequest.of(0, 200))
                .getContent();
        Set<UUID> ids = new HashSet<>();
        for (Friendship f : friendships) {
            if (f.getRequester() != null && !f.getRequester().getId().equals(userId)) {
                ids.add(f.getRequester().getId());
            }
            if (f.getAddressee() != null && !f.getAddressee().getId().equals(userId)) {
                ids.add(f.getAddressee().getId());
            }
        }
        return ids;
    }

    private Map<UUID, User> loadUsersMap(List<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userRepo.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
    }

    private Map<UUID, UserStats> loadStatsMap(List<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Set<UUID> set = new HashSet<>(userIds);
        Map<UUID, UserStats> map = new HashMap<>();
        for (UserStats s : userStatsRepo.findAll()) {
            if (s.getUserId() != null && set.contains(s.getUserId())) {
                map.put(s.getUserId(), s);
            }
        }
        return map;
    }

    private List<TierInfoDTO> buildTierList(LeagueTier current) {
        List<LeagueTier> ordered = List.of(
                LeagueTier.MASTER,
                LeagueTier.DIAMOND,
                LeagueTier.PLATINUM,
                LeagueTier.GOLD,
                LeagueTier.SILVER);
        return ordered.stream()
                .map(t -> TierInfoDTO.builder()
                        .id(t.name().toLowerCase())
                        .name(t.getDisplayName())
                        .requirement(t == current ? "Đang ở đây" : t.getRequirementLabel())
                        .current(t == current)
                        .build())
                .toList();
    }

    private List<RewardInfoDTO> buildRewardList(LeagueTier tier) {
        List<RewardInfoDTO> list = new ArrayList<>();
        list.add(RewardInfoDTO.builder()
                .rank("Hạng 1")
                .crystal(tier.getRank1Crystal())
                .spark(tier.getRank1Spark())
                .build());
        list.add(RewardInfoDTO.builder()
                .rank("Hạng 2 - 3")
                .crystal(tier.getRank2To3Crystal())
                .spark(tier.getRank2To3Spark())
                .build());
        list.add(RewardInfoDTO.builder()
                .rank("Top 4 - 10")
                .crystal(tier.getRank4To10Crystal())
                .spark(tier.getRank4To10Spark())
                .build());
        if (tier.getSafeSpark() > 0 || tier.getSafeCrystal() > 0) {
            list.add(RewardInfoDTO.builder()
                    .rank("Giữ hạng (300+ XP)")
                    .crystal(tier.getSafeCrystal())
                    .spark(tier.getSafeSpark())
                    .build());
        }
        return list;
    }

    private WeeklyResultDTO toWeeklyResultDTO(LeagueWeeklyResult r) {
        return WeeklyResultDTO.builder()
                .id(r.getId())
                .previousTierName(r.getPreviousTier().getDisplayName())
                .newTierName(r.getNewTier().getDisplayName())
                .finalRank(r.getFinalRank())
                .totalParticipants(r.getTotalParticipants())
                .weeklyXp(r.getWeeklyXp())
                .outcome(r.getOutcome())
                .rewardCrystal(r.getRewardCrystal())
                .rewardSpark(r.getRewardSpark())
                .build();
    }

    private long calculateSecondsUntilReset() {
        ZonedDateTime now = ZonedDateTime.now(VN_ZONE);
        ZonedDateTime nextMonday = now.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .toLocalDate().atStartOfDay(VN_ZONE);
        return Math.max(0L, Duration.between(now, nextMonday).getSeconds());
    }

    private int calculateLevel(int totalXp) {
        return (int) Math.floor(Math.sqrt(Math.max(0, totalXp) / 100.0)) + 1;
    }

    private String resolveTitle(int level) {
        if (level >= 30) return "Bậc Thầy Ngôn Ngữ";
        if (level >= 20) return "Kẻ Săn Từ Vựng";
        if (level >= 10) return "Học Giả Chăm Chỉ";
        if (level >= 5) return "Người Giữ Lửa";
        return "Tân Binh Triển Vọng";
    }

    private String resolveDisplayName(User u) {
        if (u.getFullName() != null && !u.getFullName().isBlank()) {
            return u.getFullName();
        }
        return u.getUsername();
    }

    private String buildInitials(String name) {
        if (name == null || name.isBlank()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private int extractMetricScore(EntryDTO entry, String metric) {
        return switch (metric) {
            case "words" -> entry.getWords();
            case "streak" -> entry.getStreak();
            default -> entry.getXp();
        };
    }

    private String normalizeScope(String scope) {
        if (scope == null) return "weekly";
        return switch (scope.toLowerCase()) {
            case "monthly", "alltime", "friends" -> scope.toLowerCase();
            default -> "weekly";
        };
    }

    private String normalizeMetric(String metric) {
        if (metric == null) return "xp";
        return switch (metric.toLowerCase()) {
            case "words", "streak" -> metric.toLowerCase();
            default -> "xp";
        };
    }
}
