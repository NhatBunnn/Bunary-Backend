package com.bunary.vocab.learning.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.dto.request.GenerateStoryReqDTO;
import com.bunary.vocab.learning.dto.request.RoadmapUpdateReqDTO;
import com.bunary.vocab.learning.dto.request.Sm2ReviewReqDTO;
import com.bunary.vocab.learning.dto.request.StartLearningSessionReqDTO;
import com.bunary.vocab.learning.dto.request.SubmitStage3ReqDTO;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO.SceneDTO;
import com.bunary.vocab.learning.service.impl.CloudflareAiStoryService.GeneratedScript;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.bunary.vocab.learning.dto.response.LeaderboardItemResDTO;
import com.bunary.vocab.learning.dto.response.MemoryDiagnosticResDTO;
import com.bunary.vocab.learning.dto.response.StartLearningSessionResDTO;
import com.bunary.vocab.learning.dto.response.StartLearningSessionResDTO.OptionDTO;
import com.bunary.vocab.learning.dto.response.StartLearningSessionResDTO.Stage3QuestionDTO;
import com.bunary.vocab.learning.dto.response.SubmitStage3ResDTO;
import com.bunary.vocab.learning.dto.response.SubmitStage3ResDTO.QuestionResultDTO;
import com.bunary.vocab.learning.dto.response.UserWordSetRoadmapProgressResDTO;
import com.bunary.vocab.learning.dto.response.UserWordProgressResDTO;
import com.bunary.vocab.learning.model.LearningSession;
import com.bunary.vocab.learning.model.UserWordSetRoadmapProgress;
import com.bunary.vocab.learning.model.UserWordProgress;
import com.bunary.vocab.learning.model.WordSetAiStory;
import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;
import com.bunary.vocab.learning.repository.LearningSessionRepository;
import com.bunary.vocab.learning.repository.UserWordSetRoadmapProgressRepository;
import com.bunary.vocab.learning.repository.UserWordProgressRepository;
import com.bunary.vocab.learning.repository.WordSetAiStoryRepository;
import com.bunary.vocab.learning.service.IAdaptiveLearningSvc;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.word.model.Word;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.word.repository.WordRepository;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.service.IUserStatsSvc;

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
    private final UserWordSetRoadmapProgressRepository userRoadmapProgressRepo;
    private final WordSetAiStoryRepository wordSetAiStoryRepo;
    private final LearningSessionRepository learningSessionRepo;
    private final IUserStatsSvc userStatsSvc;

    @Override
    @Transactional(readOnly = true)
    public MemoryDiagnosticResDTO getMemoryDiagnostics(Long wordSetId) {
        UUID userId = getCurrentUserId();
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        long totalWordsCount = wordRepository.countByWordSetId(wordSetId);
        int totalWords = (int) totalWordsCount;

        long learned = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId,
                MemoryStatusEnum.LEARNED);
        long learning = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId,
                MemoryStatusEnum.LEARNING);

        // Số từ chưa tương tác hoặc có status UNLEARNED
        long unlearned = userWordProgressRepo.countByUserIdAndWord_WordSet_IdAndStatus(userId, wordSetId,
                MemoryStatusEnum.UNLEARNED);
        long interactedCount = learned + learning + unlearned;

        // Từ chưa từng học cũng được tính vào nhóm Chưa thuộc (Đỏ)
        int effectiveUnlearned = (int) (unlearned + Math.max(0, totalWords - interactedCount));
        int effectiveLearned = (int) learned;
        int effectiveLearning = (int) learning;

        double learnedPercent = totalWords > 0 ? Math.round((effectiveLearned * 100.0 / totalWords) * 10.0) / 10.0
                : 0.0;
        double learningPercent = totalWords > 0 ? Math.round((effectiveLearning * 100.0 / totalWords) * 10.0) / 10.0
                : 0.0;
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
        userStatsSvc.recordStudyActivity(userId);

        return mapToWordProgressDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserWordProgressResDTO> getWordsDueForReview(Long wordSetId) {
        UUID userId = getCurrentUserId();
        List<UserWordProgress> dueWords = userWordProgressRepo.findWordsDueForReview(userId, wordSetId,
                LocalDate.now());
        List<UserWordProgressResDTO> results = new ArrayList<>();
        for (UserWordProgress p : dueWords) {
            results.add(mapToWordProgressDTO(p));
        }
        return results;
    }

    @Override
    @Transactional
    public UserWordSetRoadmapProgressResDTO getRoadmapProgress(Long wordSetId) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        UserWordSetRoadmapProgress progress = userRoadmapProgressRepo.findByUserIdAndWordSetId(userId, wordSetId)
                .orElseGet(() -> {
                    UserWordSetRoadmapProgress created = UserWordSetRoadmapProgress.builder()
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
    public StartLearningSessionResDTO startLearningSession(StartLearningSessionReqDTO req) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(req.getWordSetId());

        List<Word> words = wordRepository.findByWordSetId(wordSet.getId());
        if (words == null || words.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bộ từ vựng chưa có từ nào để học");
        }

        List<Stage3QuestionDTO> stage3Questions = null;
        String answerKeyJson = null;

        if (req.getStage() == 3) {
            Map<Long, String> answerKey = new HashMap<>();
            stage3Questions = buildStage3Questions(words, answerKey);
            try {
                answerKeyJson = objectMapper.writeValueAsString(answerKey);
            } catch (Exception e) {
                throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR, "Không thể khởi tạo đề thi");
            }
        }

        Instant now = Instant.now();
        LearningSession session = LearningSession.builder()
                .user(user)
                .wordSet(wordSet)
                .stage(req.getStage())
                .wordCount(words.size())
                .answerKeyJson(answerKeyJson)
                .startedAt(now)
                .expiresAt(now.plus(Duration.ofHours(2)))
                .used(false)
                .build();

        LearningSession saved = learningSessionRepo.save(session);

        return StartLearningSessionResDTO.builder()
                .sessionId(saved.getId())
                .wordSetId(wordSet.getId())
                .stage(req.getStage())
                .startedAt(now)
                .questions(stage3Questions)
                .build();
    }

    @Override
    @Transactional
    public SubmitStage3ResDTO submitStage3Test(Long wordSetId, SubmitStage3ReqDTO req) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        LearningSession session = validateAndConsumeSession(req.getSessionId(), userId, wordSetId, 3);
        Instant now = Instant.now();
        int durationSeconds = (int) Math.max(0L, Duration.between(session.getStartedAt(), now).getSeconds());

        Map<String, String> answerKey;
        try {
            answerKey = objectMapper.readValue(
                    session.getAnswerKeyJson(),
                    new TypeReference<Map<String, String>>() {
                    });
        } catch (Exception e) {
            throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR, "Không thể đọc đáp án phiên thi");
        }

        Map<Long, String> userAnswers = new HashMap<>();
        if (req.getAnswers() != null) {
            for (SubmitStage3ReqDTO.Stage3AnswerItemDTO item : req.getAnswers()) {
                userAnswers.put(item.getQuestionId(), item.getSelectedOptionId());
            }
        }

        int totalQuestions = answerKey.size();
        int correctCount = 0;
        List<QuestionResultDTO> results = new ArrayList<>();

        for (Map.Entry<String, String> entry : answerKey.entrySet()) {
            Long qId = Long.valueOf(entry.getKey());
            String correctOptionId = entry.getValue();
            String selectedOptionId = userAnswers.get(qId);
            boolean isCorrect = correctOptionId != null && correctOptionId.equals(selectedOptionId);
            if (isCorrect) {
                correctCount++;
            }
            results.add(QuestionResultDTO.builder()
                    .questionId(qId)
                    .selectedOptionId(selectedOptionId)
                    .correctOptionId(correctOptionId)
                    .isCorrect(isCorrect)
                    .build());
        }

        int score = totalQuestions > 0 ? (int) Math.round((correctCount * 100.0) / totalQuestions) : 0;

        UserWordSetRoadmapProgress progress = getOrCreateRoadmapProgress(user, wordSet);
        applyStage3Result(progress, score, durationSeconds, now);
        progress.setLastStudiedAt(now);
        UserWordSetRoadmapProgress saved = userRoadmapProgressRepo.save(progress);

        return SubmitStage3ResDTO.builder()
                .score(score)
                .correctCount(correctCount)
                .totalQuestions(totalQuestions)
                .durationSeconds(durationSeconds)
                .passed(score >= 80)
                .roadmap(mapToRoadmapDTO(saved))
                .results(results)
                .build();
    }

    @Override
    @Transactional
    public UserWordSetRoadmapProgressResDTO updateRoadmapProgress(Long wordSetId, RoadmapUpdateReqDTO req) {
        UUID userId = getCurrentUserId();
        User user = getUserOrThrow(userId);
        WordSet wordSet = getWordSetOrThrow(wordSetId);

        if (req.getSessionId() != null) {
            int expectedStage = Boolean.TRUE.equals(req.getStage1Completed()) ? 1
                    : (req.getStage2Score() != null ? 2 : (req.getStep() != null ? req.getStep() : 1));
            validateAndConsumeSession(req.getSessionId(), userId, wordSetId, expectedStage);
        }

        UserWordSetRoadmapProgress progress = getOrCreateRoadmapProgress(user, wordSet);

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

        // 3. Cập nhật Trạm 3 (fallback nếu có gọi qua endpoint cũ)
        if (req.getStage3Score() != null) {
            applyStage3Result(progress, req.getStage3Score(), req.getStage3DurationSeconds(), Instant.now());
        }

        if (req.getStep() != null && req.getStep() > progress.getCurrentStep()) {
            progress.setCurrentStep(req.getStep());
        }

        progress.setLastStudiedAt(Instant.now());
        UserWordSetRoadmapProgress saved = userRoadmapProgressRepo.save(progress);

        return mapToRoadmapDTO(saved);
    }

    private UserWordSetRoadmapProgress getOrCreateRoadmapProgress(User user, WordSet wordSet) {
        return userRoadmapProgressRepo.findByUserIdAndWordSetId(user.getId(), wordSet.getId())
                .orElseGet(() -> UserWordSetRoadmapProgress.builder()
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
    }

    private void applyStage3Result(UserWordSetRoadmapProgress progress, Integer score, Integer durationSeconds,
            Instant now) {
        boolean isBetterScore = score > progress.getStage3HighestScore();
        boolean isSameScoreFaster = score.equals(progress.getStage3HighestScore())
                && durationSeconds != null
                && (progress.getStage3DurationSeconds() == 0 || durationSeconds < progress.getStage3DurationSeconds());

        if (isBetterScore || isSameScoreFaster) {
            progress.setStage3HighestScore(score);
            if (durationSeconds != null) {
                progress.setStage3DurationSeconds(durationSeconds);
            }
        }

        if (score >= 80) {
            progress.setCurrentStep(4);
            if (!Boolean.TRUE.equals(progress.getIsMastered()) && progress.getMasteredAt() == null) {
                progress.setMasteredAt(now);
            }
            progress.setIsMastered(true);
            progress.setUnlockedStory(true);
        }
    }

    private LearningSession validateAndConsumeSession(UUID sessionId, UUID userId, Long wordSetId, int expectedStage) {
        if (sessionId == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Thiếu mã phiên học hợp lệ");
        }
        LearningSession session = learningSessionRepo.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Phiên học không tồn tại"));

        if (!session.getWordSet().getId().equals(wordSetId) || !session.getStage().equals(expectedStage)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Phiên học không khớp với bộ từ hoặc trạm hiện tại");
        }

        Instant now = Instant.now();
        if (session.getExpiresAt().isBefore(now)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Phiên học đã hết hạn, vui lòng bắt đầu lại");
        }

        long elapsedSeconds = Math.max(0L, Duration.between(session.getStartedAt(), now).getSeconds());
        long minSeconds = Math.min(20L, Math.max(3L, session.getWordCount()));
        if (elapsedSeconds < minSeconds) {
            throw new ApiException(ErrorCode.INVALID_REQUEST,
                    "Bạn hoàn thành quá nhanh (" + elapsedSeconds + "s). Vui lòng học nghiêm túc tối thiểu "
                            + minSeconds + "s!");
        }

        int updated = learningSessionRepo.markUsedIfUnused(sessionId, userId, now);
        if (updated == 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Phiên học này đã được sử dụng");
        }

        userStatsSvc.recordStudyActivity(userId);
        return session;
    }

    private List<Stage3QuestionDTO> buildStage3Questions(List<Word> words, Map<Long, String> answerKeyOut) {
        List<Word> shuffledWords = new ArrayList<>(words);
        Collections.shuffle(shuffledWords);

        List<Stage3QuestionDTO> questions = new ArrayList<>();
        String[] optionIds = { "a", "b", "c", "d" };

        for (Word word : shuffledWords) {
            boolean isMeaningToTerm = ThreadLocalRandom.current().nextBoolean();
            String correctText = isMeaningToTerm ? word.getTerm() : word.getMeaning();

            List<String> wrongTexts = new ArrayList<>();
            int tries = 0;
            while (wrongTexts.size() < 3 && tries < 25) {
                tries++;
                Word randomWord = words.get(ThreadLocalRandom.current().nextInt(words.size()));
                String candidate = isMeaningToTerm ? randomWord.getTerm() : randomWord.getMeaning();
                if (candidate != null && !candidate.isBlank()
                        && !candidate.equals(correctText)
                        && !wrongTexts.contains(candidate)) {
                    wrongTexts.add(candidate);
                }
            }
            while (wrongTexts.size() < 3) {
                wrongTexts.add(isMeaningToTerm
                        ? "Option #" + (wrongTexts.size() + 1)
                        : "Ý nghĩa dự phòng #" + (wrongTexts.size() + 1));
            }

            List<String> allTexts = new ArrayList<>();
            allTexts.add(correctText);
            allTexts.addAll(wrongTexts);
            Collections.shuffle(allTexts);

            List<OptionDTO> options = new ArrayList<>();
            String correctOptionId = "a";
            for (int i = 0; i < 4; i++) {
                String optId = optionIds[i];
                String text = allTexts.get(i);
                if (text.equals(correctText)) {
                    correctOptionId = optId;
                }
                options.add(OptionDTO.builder().id(optId).text(text).build());
            }

            answerKeyOut.put(word.getId(), correctOptionId);

            questions.add(Stage3QuestionDTO.builder()
                    .id(word.getId())
                    .promptLabel(isMeaningToTerm ? "Nghĩa: \"" + word.getMeaning() + "\"" : word.getTerm())
                    .term(word.getTerm())
                    .ipa(isMeaningToTerm ? null : word.getIpa())
                    .allowAudio(!isMeaningToTerm)
                    .question(isMeaningToTerm
                            ? "Từ vựng nào mang nghĩa '" + word.getMeaning() + "'?"
                            : "Từ '" + word.getTerm() + "' có nghĩa là gì?")
                    .options(options)
                    .build());
        }

        return questions;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardItemResDTO> getLeaderboard(Long wordSetId) {
        List<UserWordSetRoadmapProgress> topRecords = userRoadmapProgressRepo.findLeaderboardTopByWordSetId(
                wordSetId, PageRequest.of(0, 5));

        List<LeaderboardItemResDTO> leaderboard = new ArrayList<>();
        int rank = 1;
        for (UserWordSetRoadmapProgress rec : topRecords) {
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
                        .storyEn(
                                "In a bustling tech hub, Alex designed a distributed system with remarkable scalability. By maintaining low latency and robust fault tolerance, the microservices remained resilient even during peak traffic spikes.")
                        .storyVi(
                                "Tại một trung tâm công nghệ sôi động, Alex đã thiết kế một hệ thống phân tán với khả năng mở rộng vượt bậc. Nhờ duy trì độ trễ thấp và khả năng chịu lỗi bền bỉ, các vi dịch vụ vẫn đứng vững kiên cường ngay cả trong giờ cao điểm nghẽn mạng.")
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
        } catch (Exception ignored) {
        }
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

        // 2. Gọi FLUX.2-klein-4b với ảnh lưới mồi 384x288 để vẽ 9 khung hình trong 1
        // ảnh duy nhất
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
            } catch (Exception ignored) {
            }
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

    private UserWordSetRoadmapProgressResDTO mapToRoadmapDTO(UserWordSetRoadmapProgress p) {
        return UserWordSetRoadmapProgressResDTO.builder()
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
