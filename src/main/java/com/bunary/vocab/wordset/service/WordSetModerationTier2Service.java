package com.bunary.vocab.wordset.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.ai.service.impl.LlmClientService;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.word.model.Word;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.notification.dto.param.NotificationParam;
import com.bunary.vocab.notification.model.enums.NotificationType;
import com.bunary.vocab.notification.model.enums.TargetType;
import com.bunary.vocab.notification.service.INotificationSvc;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.user.dto.event.ActorEventDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Tầng 2 kiểm duyệt tự động (Async qua AiQueueService): dùng Gemini/Groq đánh giá chất lượng, ngữ nghĩa và an toàn nội dung.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WordSetModerationTier2Service {

    private static final int MAX_SAMPLE_WORDS = 35;

    private final WordSetRepository wordSetRepository;
    private final LlmClientService llmClientService;
    private final ObjectMapper objectMapper;
    private final INotificationSvc notificationSvc;

    public Map<String, Object> moderateWordSet(Long wordSetId, Long expectedVersion) {
        WordSet snapshot = wordSetRepository.findByIdWithWordsAndUser(wordSetId).orElse(null);
        if (snapshot == null) {
            log.warn("WordSet {} not found during Tier 2 moderation.", wordSetId);
            return Map.of("skipped", true, "reason", "not_found");
        }

        if (!Objects.equals(snapshot.getModerationVersion(), expectedVersion)) {
            log.info("Skipping stale Tier 2 moderation for WordSet {} (expected v{}, current v{}).",
                    wordSetId, expectedVersion, snapshot.getModerationVersion());
            return Map.of("skipped", true, "reason", "stale_version");
        }

        boolean approved;
        String reason;
        boolean technicalFailure = false;

        try {
            List<Word> sampleWords = pickRepresentativeWords(snapshot.getWords(), MAX_SAMPLE_WORDS);
            String prompt = buildPrompt(snapshot.getTitle(), snapshot.getDescription(), sampleWords);
            String systemPrompt = "You are a strict vocabulary content moderator for an English learning app. " +
                    "Output ONLY a valid JSON object with keys 'approved' (boolean) and 'reason' (concise Vietnamese string).";

            String jsonText = llmClientService.generateJson(systemPrompt, prompt, 0.2, 500);
            JsonNode root = objectMapper.readTree(jsonText);

            if (!root.has("approved") || !root.get("approved").isBoolean()) {
                throw new IllegalStateException("AI response missing boolean 'approved' field: " + jsonText);
            }

            approved = root.get("approved").asBoolean();
            reason = root.path("reason").asText("").trim();
            if (!approved && reason.isEmpty()) {
                reason = "Nội dung từ vựng hoặc nghĩa chưa đạt chuẩn chất lượng học tập.";
            }
        } catch (Exception e) {
            log.error("Tier 2 AI moderation failed for WordSet {}: {}", wordSetId, e.getMessage());
            technicalFailure = true;
            approved = false;
            reason = "Hệ thống kiểm duyệt tạm thời gặp sự cố, vui lòng bấm Gửi duyệt lại.";
        }

        ModerationStatusEnum finalStatus = technicalFailure
                ? ModerationStatusEnum.FAILED
                : (approved ? ModerationStatusEnum.APPROVED : ModerationStatusEnum.REJECTED);

        boolean updated = applyModerationResult(wordSetId, expectedVersion, finalStatus, approved ? null : reason);
        if (updated && snapshot.getUser() != null) {
            sendModerationNotification(snapshot.getUser(), snapshot.getId(), snapshot.getTitle(),
                    snapshot.getVisibility(), finalStatus, reason);
        }

        return Map.of(
                "wordSetId", wordSetId,
                "status", finalStatus.name(),
                "reason", reason != null ? reason : ""
        );
    }

    @Transactional
    protected boolean applyModerationResult(Long wordSetId, Long expectedVersion,
            ModerationStatusEnum status, String reason) {
        WordSet current = wordSetRepository.findById(wordSetId).orElse(null);
        if (current == null || !Objects.equals(current.getModerationVersion(), expectedVersion)) {
            return false;
        }

        current.setModerationStatus(status);
        current.setModerationReason(truncate(reason, 480));
        wordSetRepository.save(current);
        return true;
    }

    private List<Word> pickRepresentativeWords(List<Word> words, int maxCount) {
        if (words == null || words.isEmpty()) {
            return List.of();
        }
        if (words.size() <= maxCount) {
            return words;
        }

        List<Word> sampled = new ArrayList<>(maxCount);
        double step = (double) (words.size() - 1) / (maxCount - 1);
        for (int i = 0; i < maxCount; i++) {
            int idx = (int) Math.round(i * step);
            sampled.add(words.get(idx));
        }
        return sampled;
    }

    private String buildPrompt(String title, String description, List<Word> words) {
        StringBuilder sb = new StringBuilder();
        sb.append("Evaluate this vocabulary set for quality, semantic accuracy, and safety.\n");
        sb.append("Title: ").append(safe(title)).append("\n");
        if (description != null && !description.isBlank()) {
            sb.append("Description: ").append(safe(description)).append("\n");
        }
        sb.append("Sample words (term -> meaning):\n");
        for (int i = 0; i < words.size(); i++) {
            Word w = words.get(i);
            sb.append(i + 1).append(". ")
                    .append(safe(w.getTerm()))
                    .append(" -> ")
                    .append(safe(w.getMeaning()));
            if (w.getExample() != null && !w.getExample().isBlank()) {
                sb.append(" (Ex: ").append(safe(w.getExample())).append(")");
            }
            sb.append("\n");
        }
        sb.append("\nReject (approved = false) ONLY if:\n");
        sb.append("- Random gibberish/keyboard smashing (e.g. 'asdf', 'qwer') or meaningless pairs.\n");
        sb.append("- Obviously wrong/troll translations (e.g. 'apple -> xe máy').\n");
        sb.append("- Profanity, hate speech, 18+ content, spam, or advertising.\n");
        sb.append("Otherwise set approved = true.\n");
        sb.append("Return JSON: {\"approved\": true/false, \"reason\": \"Lý do ngắn gọn bằng tiếng Việt\"}");
        return sb.toString();
    }

    private void sendModerationNotification(User owner, Long wordSetId, String title,
            VisibilityEnum visibility, ModerationStatusEnum status, String reason) {
        try {
            UUID ownerId = owner.getId();
            ActorEventDTO actor = ActorEventDTO.builder()
                    .id(ownerId)
                    .fullName("Hệ thống kiểm duyệt")
                    .avatar(owner.getAvatar())
                    .build();

            String notifTitle;
            String notifMessage;
            if (status == ModerationStatusEnum.APPROVED) {
                notifTitle = "Kiểm duyệt thành công";
                notifMessage = visibility == VisibilityEnum.PUBLIC
                        ? "Bộ từ vựng <strong>" + safe(title) + "</strong> đã được duyệt và hiển thị công khai."
                        : "Bộ từ vựng <strong>" + safe(title) + "</strong> đã vượt qua kiểm duyệt.";
            } else if (status == ModerationStatusEnum.REJECTED) {
                notifTitle = "Kiểm duyệt thất bại";
                notifMessage = "Bộ từ vựng <strong>" + safe(title) + "</strong> chưa đạt kiểm duyệt: " + safe(reason);
            } else {
                notifTitle = "Lỗi kiểm duyệt";
                notifMessage = "Bộ từ vựng <strong>" + safe(title) + "</strong> tạm thời chưa thể kiểm duyệt. Vui lòng bấm Gửi duyệt lại.";
            }

            NotificationParam param = NotificationParam.builder()
                    .actor(actor)
                    .receiverId(ownerId)
                    .type(NotificationType.SYSTEM)
                    .targetType(TargetType.WORDSET)
                    .targetId(String.valueOf(wordSetId))
                    .title(notifTitle)
                    .message(notifMessage)
                    .build();

            notificationSvc.notifyUser(param);
        } catch (Exception e) {
            log.warn("Failed to send moderation notification for WordSet {}: {}", wordSetId, e.getMessage());
        }
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
