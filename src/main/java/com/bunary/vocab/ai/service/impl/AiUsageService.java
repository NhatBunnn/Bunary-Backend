package com.bunary.vocab.ai.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.ai.dto.request.SuggestWordsReqDTO;
import com.bunary.vocab.ai.dto.response.AiUsageResDTO;
import com.bunary.vocab.ai.dto.response.AutoFillResDTO;
import com.bunary.vocab.ai.dto.response.AutoFillWordDTO;
import com.bunary.vocab.ai.dto.response.GeminiSuggestResult;
import com.bunary.vocab.ai.dto.response.SuggestWordsResDTO;
import com.bunary.vocab.ai.model.UserAiUsage;
import com.bunary.vocab.ai.repository.UserAiUsageRepo;
import com.bunary.vocab.ai.service.IAiUsageService;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.model.User;
import com.bunary.vocab.model.WordResource;
import com.bunary.vocab.model.WordResourceImg;
import com.bunary.vocab.payment.model.CrystalTransaction;
import com.bunary.vocab.payment.model.enums.CrystalTransactionType;
import com.bunary.vocab.payment.repository.CrystalTransactionRepository;
import com.bunary.vocab.repository.UserRepository;
import com.bunary.vocab.repository.WordResourceRepo;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.model.UserStats;
import com.bunary.vocab.user.repository.UserStatsRepo;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AiUsageService implements IAiUsageService {

    private final UserAiUsageRepo userAiUsageRepo;
    private final UserStatsRepo userStatsRepo;
    private final WordResourceRepo wordResourceRepo;
    private final UserRepository userRepository;
    private final CrystalTransactionRepository crystalTransactionRepo;
    private final SecurityUtil securityUtil;
    private final GeminiService geminiService;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String MEDIA_PREFIX = "/images/word_images/";

    @Override
    @Transactional
    public AiUsageResDTO getUsage() {
        UUID userId = securityUtil.getCurrentUserId();
        UserAiUsage usage = getOrInitUsage(userId);
        return buildUsageResponse(usage, userId);
    }

    @Override
    @Transactional
    public AiUsageResDTO buyCredits(int credits) {
        UUID userId = securityUtil.getCurrentUserId();
        int cost;

        switch (credits) {
            case 20:
                cost = 50;
                break;
            case 50:
                cost = 100;
                break;
            case 100:
                cost = 180;
                break;
            default:
                throw new ApiException(ErrorCode.INVALID_REQUEST);
        }

        User user = userRepository.findById(userId).orElse(null);
        long currentCrystal = user != null && user.getCrystalBalance() != null ? user.getCrystalBalance() : 0L;

        // Fallback kiểm tra spark trong user_stats
        UserStats userStats = userStatsRepo.findFirstByUserId(userId).orElse(null);
        if (currentCrystal == 0 && userStats != null && userStats.getSpark() > 0) {
            currentCrystal = userStats.getSpark();
            if (user != null) {
                user.setCrystalBalance(currentCrystal);
            }
        }

        if (currentCrystal < cost) {
            throw new ApiException(ErrorCode.INSUFFICIENT_CRYSTAL);
        }

        long newBalance = currentCrystal - cost;

        // Trừ Crystal trong users và lưu lịch sử giao dịch
        if (user != null) {
            user.setCrystalBalance(newBalance);
            userRepository.save(user);

            CrystalTransaction tx = CrystalTransaction.builder()
                    .user(user)
                    .amount(-cost)
                    .balanceAfter(newBalance)
                    .type(CrystalTransactionType.UNLOCK_FEATURE)
                    .description("Mua " + credits + " AI Credits")
                    .build();
            crystalTransactionRepo.save(tx);
        }

        if (userStats != null) {
            userStats.setSpark((int) Math.min(Integer.MAX_VALUE, newBalance));
            userStatsRepo.save(userStats);
        }

        // Cộng AI Credits
        UserAiUsage usage = getOrInitUsage(userId);
        usage.setBonusCredits(usage.getBonusCredits() + credits);
        userAiUsageRepo.save(usage);

        return buildUsageResponse(usage, userId);
    }

    @Override
    @Transactional
    public AutoFillResDTO autoFill(List<String> terms) {
        if (terms == null || terms.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        // Lọc các từ hợp lệ
        List<String> validTerms = terms.stream()
                .filter(t -> t != null && !t.trim().isEmpty())
                .map(String::trim)
                .toList();

        if (validTerms.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        UUID userId = securityUtil.getCurrentUserId();
        UserAiUsage usage = getOrInitUsage(userId);

        // Nút "Tự động điền" hoàn toàn miễn phí, không trừ AI usage!

        // Tra cứu từng từ trong kho từ điển word_resources
        List<AutoFillWordDTO> results = new ArrayList<>();
        for (String term : terms) {
            results.add(lookupWord(term, null));
        }

        return AutoFillResDTO.builder()
                .results(results)
                .usage(buildUsageResponse(usage, userId))
                .build();
    }

    @Override
    @Transactional
    public SuggestWordsResDTO suggestWords(SuggestWordsReqDTO req) {
        return suggestWordsForUser(securityUtil.getCurrentUserId(), req);
    }

    @Override
    @Transactional
    public SuggestWordsResDTO suggestWordsForUser(UUID userId, SuggestWordsReqDTO req) {
        if (req == null) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        String topic;
        if ("CUSTOM".equalsIgnoreCase(req.getTopicType())) {
            topic = req.getCustomPrompt() != null ? req.getCustomPrompt().trim() : "";
        } else {
            String title = req.getTitle() != null ? req.getTitle().trim() : "";
            String desc = req.getDescription() != null ? req.getDescription().trim() : "";
            topic = title + (!desc.isEmpty() ? " - " + desc : "");
        }

        if (topic.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        UserAiUsage usage = getOrInitUsage(userId);

        // Kiểm tra và trừ 1 lượt AI Usage (ưu tiên Free daily quota trước, sau đó trừ
        // Bonus credits)
        int freeRemaining = Math.max(0, usage.getDailyLimit() - usage.getDailyUsed());
        if (freeRemaining > 0) {
            usage.setDailyUsed(usage.getDailyUsed() + 1);
        } else if (usage.getBonusCredits() > 0) {
            usage.setBonusCredits(usage.getBonusCredits() - 1);
        } else {
            throw new ApiException(ErrorCode.AI_USAGE_EXHAUSTED);
        }
        userAiUsageRepo.save(usage);

        // Gọi Gemini AI để sinh danh sách từ vựng và mô tả
        GeminiSuggestResult geminiResult = geminiService.suggestVocabulary(topic, req.getLevel(), req.getCount());
        List<AutoFillWordDTO> aiWords = geminiResult.getWords() != null ? geminiResult.getWords() : new ArrayList<>();
        String description = geminiResult.getDescription();

        // Đối chiếu từng từ với Database word_resources để lấy nghĩa, ipa và hình ảnh
        // đầy đủ nhất
        List<AutoFillWordDTO> enrichedWords = new ArrayList<>();
        for (AutoFillWordDTO aiWord : aiWords) {
            enrichedWords.add(lookupWord(aiWord.getTerm(), aiWord));
        }

        // Chọn 1 từ phù hợp/gần nhất với tiêu đề hoặc có ảnh trong word_resources để
        // làm ảnh bìa bộ từ
        String suggestedThumbnail = "";
        String topicLower = topic != null ? topic.toLowerCase().trim() : "";

        // Ưu tiên 1: từ có term xuất hiện trong topic hoặc title mà có ảnh
        for (AutoFillWordDTO w : enrichedWords) {
            if (w.getThumbnail() != null && !w.getThumbnail().trim().isEmpty()) {
                String termLower = w.getTerm() != null ? w.getTerm().toLowerCase().trim() : "";
                if (!termLower.isEmpty() && (topicLower.contains(termLower) || termLower.contains(topicLower))) {
                    suggestedThumbnail = w.getThumbnail();
                    break;
                }
            }
        }

        // Ưu tiên 2: nếu chưa có, lấy từ đầu tiên trong danh sách gợi ý có ảnh từ
        // word_resources
        if (suggestedThumbnail.isEmpty()) {
            for (AutoFillWordDTO w : enrichedWords) {
                if (w.getThumbnail() != null && !w.getThumbnail().trim().isEmpty()) {
                    suggestedThumbnail = w.getThumbnail();
                    break;
                }
            }
        }

        return SuggestWordsResDTO.builder()
                .words(enrichedWords)
                .description(description)
                .suggestedThumbnail(suggestedThumbnail)
                .usage(buildUsageResponse(usage, userId))
                .build();
    }

    private AutoFillWordDTO lookupWord(String term, AutoFillWordDTO fallbackAiWord) {
        if (term == null || term.trim().isEmpty()) {
            return fallbackAiWord != null
                    ? fallbackAiWord
                    : AutoFillWordDTO.builder().term(term).found(false).build();
        }

        Optional<WordResource> wrOpt = wordResourceRepo.findByWordIgnoreCase(term.trim());
        if (wrOpt.isPresent()) {
            WordResource wr = wrOpt.get();

            String example = "";
            String exampleMeaning = "";
            if (wr.getWordResourceExamples() != null && !wr.getWordResourceExamples().isEmpty()) {
                example = wr.getWordResourceExamples().get(0).getSentence();
                exampleMeaning = wr.getWordResourceExamples().get(0).getTranslation();
            } else if (fallbackAiWord != null) {
                example = fallbackAiWord.getExample();
                exampleMeaning = fallbackAiWord.getExampleMeaning();
            }

            String thumbnail = "";
            if (wr.getWordResourceImgs() != null && !wr.getWordResourceImgs().isEmpty()) {
                Optional<WordResourceImg> primaryImg = wr.getWordResourceImgs().stream()
                        .filter(img -> img != null && Boolean.TRUE.equals(img.getIsPrimary()) && img.getUrl() != null)
                        .findFirst();

                String rawUrl = primaryImg.map(WordResourceImg::getUrl)
                        .orElseGet(() -> {
                            for (WordResourceImg img : wr.getWordResourceImgs()) {
                                if (img != null && img.getUrl() != null)
                                    return img.getUrl();
                            }
                            return "";
                        });

                if (rawUrl != null && !rawUrl.isEmpty()) {
                    if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                        thumbnail = MEDIA_PREFIX + rawUrl;
                    } else {
                        thumbnail = rawUrl;
                    }
                }
            }

            return AutoFillWordDTO.builder()
                    .term(wr.getWord())
                    .ipa(wr.getIpa() != null && !wr.getIpa().isEmpty() ? wr.getIpa()
                            : (fallbackAiWord != null ? fallbackAiWord.getIpa() : ""))
                    .partOfSpeech(wr.getPartOfSpeech() != null && !wr.getPartOfSpeech().isEmpty() ? wr.getPartOfSpeech()
                            : (fallbackAiWord != null ? fallbackAiWord.getPartOfSpeech() : ""))
                    .meaning(wr.getMeaning() != null && !wr.getMeaning().isEmpty() ? wr.getMeaning()
                            : (fallbackAiWord != null ? fallbackAiWord.getMeaning() : ""))
                    .example(example)
                    .exampleMeaning(exampleMeaning)
                    .thumbnail(thumbnail)
                    .found(true)
                    .build();
        } else if (fallbackAiWord != null) {
            return fallbackAiWord;
        } else {
            return AutoFillWordDTO.builder()
                    .term(term)
                    .found(false)
                    .build();
        }
    }

    private UserAiUsage getOrInitUsage(UUID userId) {
        LocalDate todayVN = LocalDate.now(VN_ZONE);
        UserAiUsage usage = userAiUsageRepo.findByUserId(userId).orElse(null);

        if (usage == null) {
            usage = UserAiUsage.builder()
                    .userId(userId)
                    .dailyLimit(10)
                    .dailyUsed(0)
                    .bonusCredits(0)
                    .lastResetDate(todayVN)
                    .build();
            return userAiUsageRepo.save(usage);
        }

        // Tự động reset daily_used lúc 00:00 (giờ VN)
        if (usage.getLastResetDate().isBefore(todayVN)) {
            usage.setDailyUsed(0);
            usage.setLastResetDate(todayVN);
            return userAiUsageRepo.save(usage);
        }

        return usage;
    }

    private AiUsageResDTO buildUsageResponse(UserAiUsage usage, UUID userId) {
        long crystal = userRepository.findById(userId)
                .map(u -> u.getCrystalBalance() != null ? u.getCrystalBalance() : 0L)
                .orElseGet(() -> (long) userStatsRepo.findFirstByUserId(userId)
                        .map(UserStats::getSpark)
                        .orElse(0));

        int freeRemaining = Math.max(0, usage.getDailyLimit() - usage.getDailyUsed());
        int totalAvailable = freeRemaining + usage.getBonusCredits();

        return AiUsageResDTO.builder()
                .dailyLimit(usage.getDailyLimit())
                .dailyUsed(usage.getDailyUsed())
                .freeRemaining(freeRemaining)
                .bonusCredits(usage.getBonusCredits())
                .totalAvailable(totalAvailable)
                .crystalBalance((int) Math.min(Integer.MAX_VALUE, crystal))
                .build();
    }
}
