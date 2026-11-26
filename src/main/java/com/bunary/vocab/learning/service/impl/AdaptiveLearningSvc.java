package com.bunary.vocab.learning.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.dto.request.GenerateStoryReqDTO;
import com.bunary.vocab.learning.dto.request.RoadmapUpdateReqDTO;
import com.bunary.vocab.learning.dto.request.Sm2ReviewReqDTO;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO.SceneDTO;
import com.bunary.vocab.learning.service.impl.CloudflareAiStoryService.GeneratedScript;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.bunary.vocab.learning.dto.response.LeaderboardItemResDTO;
import com.bunary.vocab.learning.dto.response.MemoryDiagnosticResDTO;
import com.bunary.vocab.learning.dto.response.UserRoadmapProgressResDTO;
import com.bunary.vocab.learning.dto.response.UserWordProgressResDTO;
import com.bunary.vocab.learning.model.UserRoadmapProgress;
import com.bunary.vocab.learning.model.UserWordProgress;
import com.bunary.vocab.learning.model.WordSetAiStory;
import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;
import com.bunary.vocab.learning.repository.UserRoadmapProgressRepository;
import com.bunary.vocab.learning.repository.UserWordProgressRepository;
import com.bunary.vocab.learning.repository.WordSetAiStoryRepository;
import com.bunary.vocab.learning.service.IAdaptiveLearningSvc;
import com.bunary.vocab.model.User;
import com.bunary.vocab.model.Word;
import com.bunary.vocab.model.WordSet;
import com.bunary.vocab.repository.UserRepository;
import com.bunary.vocab.repository.WordRepository;
import com.bunary.vocab.repository.WordSetRepository;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdaptiveLearningSvc implements IAdaptiveLearningSvc {

    private final SecurityUtil securityUtil;
    private final UserRepository userRepository;
    private final CloudflareAiStoryService cloudflareAiStoryService;
    private final ObjectMapper objectMapper;
    private final WordSetRepository wordSetRepository;
    private final WordRepository wordRepository;
    private final UserWordProgressRepository userWordProgressRepo;
    private final UserRoadmapProgressRepository userRoadmapProgressRepo;
    private final WordSetAiStoryRepository wordSetAiStoryRepo;

    @Override
    @Transactional(readOnly = true)
    public MemoryDiagnosticResDTO getMemoryDiagnostics(Long wordSetId) {
        UUID userId = getCurrentUserId();
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        long totalWordsCount = wordRepository.countByWordSetId(wordSetId);
        int totalWords = (int) totalWordsCount;

        long learned = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId, MemoryStatusEnum.LEARNED);
        long learning = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId, MemoryStatusEnum.LEARNING);
        
        // Số từ chưa tương tác hoặc có status UNLEARNED
        long unlearned = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId, MemoryStatusEnum.UNLEARNED);
        long interactedCount = learned + learning + unlearned;
        
        // Từ chưa từng học cũng được tính vào nhóm Chưa thuộc (Đỏ)
        int effectiveUnlearned = (int) (unlearned + Math.max(0, totalWords - interactedCount));
        int effectiveLearned = (int) learned;
        int effectiveLearning = (int) learning;

        double learnedPercent = totalWords > 0 ? Math.round((effectiveLearned * 100.0 / totalWords) * 10.0) / 10.0 : 0.0;
        double learningPercent = totalWords > 0 ? Math.round((effectiveLearning * 100.0 / totalWords) * 10.0) / 10.0 : 0.0;
        double unlearnedPercent = totalWords > 0 ? Math.max(0.0, 100.0 - learnedPercent - learningPercent) : 100.0;

        return MemoryDiagnosticResDTO.builder()
                .wordSetId(wordSetId)
                .totalWords(totalWords)
                .learnedCount(effectiveLearned)
                .learningCount(effectiveLearning)
                .unlearnedCount(effectiveUnlearned)
                .learnedPercent(learnedPercent)
                .learningPercent(learningPercent)
                .unlearnedPercent(unlearnedPercent)
                .build();
    }

    @Override
    @Transactional
    public UserWordProgressResDTO submitWordReview(Long wordSetId, Sm2ReviewReqDTO req) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        Word word = wordRepository.findById(req.getWordId())
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!word.getWordSet().getId().equals(wordSetId)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }

        UserWordProgress progress = userWordProgressRepo.findByUserIdAndWordId(userId, word.getId())
                .orElseGet(() -> UserWordProgress.builder()
                        .user(user)
                        .word(word)
                        .repetitions(0)
                        .easinessFactor(2.5)
                        .intervalDays(1)
                        .nextReviewDate(LocalDate.now().plusDays(1))
                        .status(MemoryStatusEnum.UNLEARNED)
                        .createdAt(Instant.now())
                        .build());

        // Tính điểm chất lượng câu trả lời q (0 - 5) theo thuật toán SM-2
        int q = req.getGrade() != null ? Math.max(0, Math.min(5, req.getGrade()))
                : deriveGradeFromResponse(req.getIsCorrect(), req.getResponseTimeMs());

        // Công thức điều chỉnh hệ số dễ nhớ EF' của SM-2
        double currentEf = progress.getEasinessFactor() != null ? progress.getEasinessFactor() : 2.5;
        double newEf = currentEf + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
        if (newEf < 1.3) {
            newEf = 1.3;
        }

        int reps = progress.getRepetitions() != null ? progress.getRepetitions() : 0;
        int interval = progress.getIntervalDays() != null ? progress.getIntervalDays() : 1;
        MemoryStatusEnum newStatus;

        if (q < 3) {
            // Trả lời sai hoặc quên: reset chuỗi lặp lại về 0, ôn lại vào ngày mai
            reps = 0;
            interval = 1;
            newStatus = MemoryStatusEnum.UNLEARNED;
        } else {
            // Nhớ đúng: tăng chuỗi lặp lại và tính khoảng cách ngày ôn tập theo SM-2
            reps += 1;
            if (reps == 1) {
                interval = 1;
            } else if (reps == 2) {
                interval = 6;
            } else {
                interval = (int) Math.round(interval * newEf);
            }
            newStatus = (reps >= 3) ? MemoryStatusEnum.LEARNED : MemoryStatusEnum.LEARNING;
        }

        progress.setRepetitions(reps);
        progress.setEasinessFactor(Math.round(newEf * 100.0) / 100.0);
        progress.setIntervalDays(interval);
        progress.setNextReviewDate(LocalDate.now().plusDays(interval));
        progress.setStatus(newStatus);
        progress.setLastReviewedAt(Instant.now());

        UserWordProgress saved = userWordProgressRepo.save(progress);

        return mapToWordProgressDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserWordProgressResDTO> getWordsDueForReview(Long wordSetId) {
        UUID userId = getCurrentUserId();
        List<UserWordProgress> dueWords = userWordProgressRepo.findWordsDueForReview(userId, wordSetId, LocalDate.now());
        List<UserWordProgressResDTO> results = new ArrayList<>();
        for (UserWordProgress p : dueWords) {
            results.add(mapToWordProgressDTO(p));
        }
        return results;
    }

    @Override
    @Transactional
    public UserRoadmapProgressResDTO getRoadmapProgress(Long wordSetId) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        UserRoadmapProgress progress = userRoadmapProgressRepo.findByUserIdAndWordSetId(userId, wordSetId)
                .orElseGet(() -> {
                    UserRoadmapProgress created = UserRoadmapProgress.builder()
                            .user(user)
                            .wordSet(wordSet)
                            .currentStep(1)
                            .stage1Completed(false)
                            .stage2HighestScore(0)
                            .stage3HighestScore(0)
                            .stage3DurationSeconds(0)
                            .isMastered(false)
                            .unlockedStory(false)
                            .lastStudiedAt(Instant.now())
                            .build();
                    return userRoadmapProgressRepo.save(created);
                });

        return mapToRoadmapDTO(progress);
    }

    @Override
    @Transactional
    public UserRoadmapProgressResDTO updateRoadmapProgress(Long wordSetId, RoadmapUpdateReqDTO req) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        UserRoadmapProgress progress = userRoadmapProgressRepo.findByUserIdAndWordSetId(userId, wordSetId)
                .orElseGet(() -> UserRoadmapProgress.builder()
                        .user(user)
                        .wordSet(wordSet)
                        .currentStep(1)
                        .stage1Completed(false)
                        .stage2HighestScore(0)
                        .stage3HighestScore(0)
                        .stage3DurationSeconds(0)
                        .isMastered(false)
                        .unlockedStory(false)
                        .build());

        // 1. Cập nhật Trạm 1: Lật 100% thẻ Flashcard
        if (Boolean.TRUE.equals(req.getStage1Completed())) {
            progress.setStage1Completed(true);
            if (progress.getCurrentStep() < 2) {
                progress.setCurrentStep(2); // Mở khóa Trạm 2
            }
        }

        // 2. Cập nhật Trạm 2: Trắc nghiệm (Đạt >= 80% để mở khóa Trạm 3)
        if (req.getStage2Score() != null) {
            if (req.getStage2Score() > progress.getStage2HighestScore()) {
                progress.setStage2HighestScore(req.getStage2Score());
            }
            if (req.getStage2Score() >= 80 && progress.getCurrentStep() < 3) {
                progress.setCurrentStep(3); // Mở khóa Trạm 3
            }
        }

        // 3. Cập nhật Trạm 3: Thử thách tính giờ đua Top (Đạt >= 80% để Tốt nghiệp)
        if (req.getStage3Score() != null) {
            boolean isBetterScore = req.getStage3Score() > progress.getStage3HighestScore();
            boolean isSameScoreFaster = req.getStage3Score().equals(progress.getStage3HighestScore())
                    && req.getStage3DurationSeconds() != null
                    && (progress.getStage3DurationSeconds() == 0 || req.getStage3DurationSeconds() < progress.getStage3DurationSeconds());

            if (isBetterScore || isSameScoreFaster) {
                progress.setStage3HighestScore(req.getStage3Score());
                if (req.getStage3DurationSeconds() != null) {
                    progress.setStage3DurationSeconds(req.getStage3DurationSeconds());
                }
            }

            if (req.getStage3Score() >= 80) {
                progress.setCurrentStep(4);
                progress.setIsMastered(true);
                progress.setUnlockedStory(true);
            }
        }

        if (req.getStep() != null && req.getStep() > progress.getCurrentStep()) {
            progress.setCurrentStep(req.getStep());
        }

        progress.setLastStudiedAt(Instant.now());
        UserRoadmapProgress saved = userRoadmapProgressRepo.save(progress);

        return mapToRoadmapDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardItemResDTO> getLeaderboard(Long wordSetId) {
        List<UserRoadmapProgress> topRecords = userRoadmapProgressRepo.findLeaderboardTopByWordSetId(
                wordSetId, PageRequest.of(0, 5));

        List<LeaderboardItemResDTO> leaderboard = new ArrayList<>();
        int rank = 1;
        for (UserRoadmapProgress rec : topRecords) {
            User u = rec.getUser();
            int duration = rec.getStage3DurationSeconds() != null ? rec.getStage3DurationSeconds() : 0;
            String formattedDuration = String.format("%02d:%02d", duration / 60, duration % 60);

            leaderboard.add(LeaderboardItemResDTO.builder()
                    .rank(rank++)
                    .userId(u.getId())
                    .username(u.getUsername())
                    .fullName(u.getFullName() != null ? u.getFullName() : u.getUsername())
                    .avatar(u.getAvatar())
                    .highestScore(rec.getStage3HighestScore())
                    .durationSeconds(duration)
                    .formattedDuration(formattedDuration)
                    .build());
        }

        return leaderboard;
    }

    @Override
    @Transactional(readOnly = true)
    public AiStoryResDTO getStory(Long wordSetId) {
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        WordSetAiStory story = wordSetAiStoryRepo.findFirstByWordSetIdOrderByLikesCountDesc(wordSetId)
                .orElseGet(() -> WordSetAiStory.builder()
                        .wordSet(wordSet)
                        .title("The Resilient Architect")
                        .storyEn("In a bustling tech hub, Alex designed a distributed system with remarkable scalability. By maintaining low latency and robust fault tolerance, the microservices remained resilient even during peak traffic spikes.")
                        .storyVi("Tại một trung tâm công nghệ sôi động, Alex đã thiết kế một hệ thống phân tán với khả năng mở rộng vượt bậc. Nhờ duy trì độ trễ thấp và khả năng chịu lỗi bền bỉ, các vi dịch vụ vẫn đứng vững kiên cường ngay cả trong giờ cao điểm nghẽn mạng.")
                        .highlightWords("resilient, scalability, latency, distributed system, fault tolerance")
                        .likesCount(128)
                        .createdAt(Instant.now())
                        .build());

        return mapToStoryDTO(story, wordSetId);
    }

    @Override
    @Transactional
    public AiStoryResDTO generateStory(Long wordSetId, GenerateStoryReqDTO req) {
        UUID userId = null;
        try {
            userId = getCurrentUserId();
        } catch (Exception ignored) {}
        return generateStoryForUser(userId, wordSetId, req);
    }

    @Override
    @Transactional
    public AiStoryResDTO generateStoryForUser(UUID userId, Long wordSetId, GenerateStoryReqDTO req) {
        WordSet wordSet = getWordSetOrThrow(wordSetId);
        List<Word> words = wordRepository.findByWordSetId(wordSetId);
        if (words.isEmpty()) {
            throw new IllegalStateException("Bộ từ vựng chưa có từ nào để tạo truyện!");
        }

        // Lấy tối đa 15 từ vựng tiêu biểu để tạo truyện mượt & tự nhiên
        List<String> terms = words.stream()
                .map(Word::getTerm)
                .filter(t -> t != null && !t.isBlank())
                .limit(15)
                .toList();
        String wordsCsv = String.join(", ", terms);

        String style = (req != null && req.getStyle() != null && !req.getStyle().isBlank())
                ? req.getStyle().trim()
                : CloudflareAiStoryService.DEFAULT_STYLE;
        String customChar = req != null ? req.getCharacter() : null;

        // 1. Gọi Kimi K2.7 viết kịch bản 9 cảnh
        GeneratedScript script = cloudflareAiStoryService.generateStoryScript(terms, style, customChar);

        // 2. Gọi FLUX.2-klein-4b với ảnh lưới mồi 384x288 để vẽ 9 khung hình trong 1 ảnh duy nhất
        String gridImageUrl = cloudflareAiStoryService.generateGridImage(
                wordsCsv, style, script.character(), script.scenes());

        String scenesJson = "[]";
        try {
            scenesJson = objectMapper.writeValueAsString(script.scenes());
        } catch (Exception e) {
            scenesJson = "[]";
        }

        User author = null;
        if (userId != null) {
            try {
                author = getUserOrThrow(userId);
            } catch (Exception ignored) {}
        }

        WordSetAiStory entity = wordSetAiStoryRepo.findFirstByWordSetIdOrderByLikesCountDesc(wordSetId)
                .orElse(WordSetAiStory.builder().wordSet(wordSet).likesCount(0).build());

        entity.setUser(author);
        entity.setTitle(script.title());
        entity.setStoryEn(script.storyEn());
        entity.setStoryVi(script.storyVi());
        entity.setHighlightWords(wordsCsv);
        entity.setStyle(style);
        entity.setCharacterDesc(script.character());
        entity.setScenesJson(scenesJson);
        entity.setGridImageUrl(gridImageUrl);

        WordSetAiStory saved = wordSetAiStoryRepo.save(entity);
        return mapToStoryDTO(saved, wordSetId);
    }

    private AiStoryResDTO mapToStoryDTO(WordSetAiStory story, Long wordSetId) {
        List<SceneDTO> scenes = cloudflareAiStoryService.parseScenesJson(story.getScenesJson());
        return AiStoryResDTO.builder()
                .id(story.getId())
                .wordSetId(wordSetId)
                .title(story.getTitle())
                .storyEn(story.getStoryEn())
                .storyVi(story.getStoryVi())
                .highlightWords(story.getHighlightWords())
                .style(story.getStyle())
                .characterDesc(story.getCharacterDesc())
                .gridImageUrl(story.getGridImageUrl())
                .scenes(scenes)
                .likesCount(story.getLikesCount())
                .createdAt(story.getCreatedAt())
                .build();
    }

    // --- Private Helper Methods ---

    private int deriveGradeFromResponse(Boolean isCorrect, Integer responseTimeMs) {
        if (Boolean.FALSE.equals(isCorrect)) {
            return 1; // Quên hoặc trả lời sai hoàn toàn
        }
        if (responseTimeMs == null) {
            return 4; // Mặc định trả lời đúng chuẩn
        }
        if (responseTimeMs < 3000) {
            return 5; // Phản xạ tức thì < 3s, nhớ sâu
        }
        if (responseTimeMs < 7000) {
            return 4; // Trả lời đúng bình thường 3-7s
        }
        return 3; // Nhớ chật vật > 7s
    }

    private UUID getCurrentUserId() {
        return securityUtil.getCurrentUserId();
    }

    private User getUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private WordSet getWordSetOrThrow(Long wordSetId) {
        return wordSetRepository.findById(wordSetId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private UserWordProgressResDTO mapToWordProgressDTO(UserWordProgress p) {
        return UserWordProgressResDTO.builder()
                .id(p.getId())
                .wordId(p.getWord().getId())
                .term(p.getWord().getTerm())
                .ipa(p.getWord().getIpa())
                .meaning(p.getWord().getMeaning())
                .repetitions(p.getRepetitions())
                .easinessFactor(p.getEasinessFactor())
                .intervalDays(p.getIntervalDays())
                .nextReviewDate(p.getNextReviewDate())
                .status(p.getStatus())
                .lastReviewedAt(p.getLastReviewedAt())
                .build();
    }

    private UserRoadmapProgressResDTO mapToRoadmapDTO(UserRoadmapProgress p) {
        return UserRoadmapProgressResDTO.builder()
                .id(p.getId())
                .wordSetId(p.getWordSet().getId())
                .currentStep(p.getCurrentStep())
                .stage1Completed(p.getStage1Completed())
                .stage2HighestScore(p.getStage2HighestScore())
                .stage3HighestScore(p.getStage3HighestScore())
                .stage3DurationSeconds(p.getStage3DurationSeconds())
                .isMastered(p.getIsMastered())
                .unlockedStory(p.getUnlockedStory())
                .lastStudiedAt(p.getLastStudiedAt())
                .build();
    }
}
