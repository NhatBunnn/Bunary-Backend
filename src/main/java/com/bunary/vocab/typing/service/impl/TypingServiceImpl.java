package com.bunary.vocab.typing.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.typing.dto.TypingAttemptRequest;
import com.bunary.vocab.typing.dto.TypingAttemptResponse;
import com.bunary.vocab.typing.dto.TypingLessonDTO;
import com.bunary.vocab.typing.dto.TypingSentenceDTO;
import com.bunary.vocab.typing.dto.TypingTopicDTO;
import com.bunary.vocab.typing.model.TypingLesson;
import com.bunary.vocab.typing.model.TypingSentence;
import com.bunary.vocab.typing.model.TypingTopic;
import com.bunary.vocab.typing.model.UserTypingAttempt;
import com.bunary.vocab.typing.model.UserTypingLessonProgress;
import com.bunary.vocab.typing.repository.TypingLessonRepository;
import com.bunary.vocab.typing.repository.TypingTopicRepository;
import com.bunary.vocab.typing.repository.UserTypingAttemptRepository;
import com.bunary.vocab.typing.repository.UserTypingLessonProgressRepository;
import com.bunary.vocab.typing.service.TypingService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TypingServiceImpl implements TypingService {

    private final TypingTopicRepository topicRepository;
    private final TypingLessonRepository lessonRepository;
    private final UserTypingLessonProgressRepository progressRepository;
    private final UserTypingAttemptRepository attemptRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TypingTopicDTO> getPublishedTopics(UUID userId) {
        Map<Long, UserTypingLessonProgress> progressMap = loadProgressMap(userId);
        return topicRepository.findAllByIsPublishedTrueOrderBySortOrderAscIdAsc()
                .stream()
                .map(topic -> toDto(topic, true, progressMap))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TypingTopicDTO getPublishedTopicBySlug(String slug, UUID userId) {
        TypingTopic topic = topicRepository.findBySlugAndIsPublishedTrue(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề luyện gõ"));
        return toDto(topic, true, loadProgressMap(userId));
    }

    @Override
    @Transactional
    public TypingAttemptResponse submitAttempt(UUID userId, TypingAttemptRequest req) {
        if (req.getLessonId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu lessonId");
        }

        TypingLesson lesson = lessonRepository.findById(req.getLessonId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));

        String mode = req.getMode() != null ? req.getMode().trim().toUpperCase() : "SHADOW";
        int accuracy = req.getAccuracy() != null ? Math.max(0, Math.min(100, req.getAccuracy())) : 0;
        int durationSec = req.getDurationSec() != null ? Math.max(0, req.getDurationSec()) : 0;
        int totalSentences = req.getTotalSentences() != null ? req.getTotalSentences() : lesson.getSentences().size();
        int completedSentences = req.getCompletedSentences() != null ? req.getCompletedSentences() : totalSentences;

        int passAccuracy = lesson.getPassAccuracy() != null ? lesson.getPassAccuracy() : 80;
        boolean passed = "TEST".equals(mode)
                && completedSentences >= totalSentences
                && accuracy >= passAccuracy;

        UserTypingAttempt attempt = UserTypingAttempt.builder()
                .userId(userId)
                .lessonId(lesson.getId())
                .mode(mode)
                .accuracy(accuracy)
                .durationSec(durationSec)
                .completedSentences(completedSentences)
                .totalSentences(totalSentences)
                .passed(passed)
                .build();
        attemptRepository.save(attempt);

        UserTypingLessonProgress progress = progressRepository
                .findByUserIdAndLessonId(userId, lesson.getId())
                .orElseGet(() -> UserTypingLessonProgress.builder()
                        .userId(userId)
                        .lessonId(lesson.getId())
                        .isCompleted(false)
                        .bestTestAccuracy(0)
                        .bestDurationSec(0)
                        .attemptsCount(0)
                        .build());

        Instant now = Instant.now();
        progress.setAttemptsCount(progress.getAttemptsCount() + 1);
        progress.setLastPracticedAt(now);

        if ("TEST".equals(mode)) {
            if (accuracy > progress.getBestTestAccuracy()) {
                progress.setBestTestAccuracy(accuracy);
            }
            if (passed) {
                progress.setIsCompleted(true);
                if (progress.getCompletedAt() == null) {
                    progress.setCompletedAt(now);
                }
                if (progress.getBestDurationSec() == 0 || (durationSec > 0 && durationSec < progress.getBestDurationSec())) {
                    progress.setBestDurationSec(durationSec);
                }
            }
        }

        progressRepository.save(progress);

        return TypingAttemptResponse.builder()
                .lessonId(lesson.getId())
                .mode(mode)
                .accuracy(accuracy)
                .durationSec(durationSec)
                .passed(passed)
                .lessonCompleted(progress.getIsCompleted())
                .bestTestAccuracy(progress.getBestTestAccuracy())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TypingTopicDTO> getAllTopicsForAdmin() {
        return topicRepository.findAllByOrderBySortOrderAscIdAsc()
                .stream()
                .map(topic -> toDto(topic, false, Map.of()))
                .toList();
    }

    @Override
    @Transactional
    public TypingTopicDTO upsertTopic(String slugParam, TypingTopicDTO dto) {
        String targetSlug = sanitizeSlug(
                (slugParam != null && !slugParam.isBlank()) ? slugParam : dto.getSlug(),
                dto.getTitle()
        );

        TypingTopic topic = topicRepository.findBySlug(targetSlug)
                .orElseGet(() -> TypingTopic.builder().slug(targetSlug).build());

        if (dto.getSlug() != null && !dto.getSlug().isBlank() && !targetSlug.equals(dto.getSlug())) {
            String newSlug = sanitizeSlug(dto.getSlug(), dto.getTitle());
            if (!newSlug.equals(topic.getSlug()) && topicRepository.existsBySlug(newSlug)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug chủ đề đã tồn tại: " + newSlug);
            }
            topic.setSlug(newSlug);
        }

        topic.setTitle(safe(dto.getTitle(), "Untitled Topic"));
        topic.setTitleVi(safe(dto.getTitleVi(), topic.getTitle()));
        topic.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : "");
        topic.setIconKey(safe(dto.getIconKey(), "plane"));
        topic.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        if (dto.getIsPublished() != null) {
            topic.setIsPublished(dto.getIsPublished());
        }

        Map<String, String> levelDescs = dto.getLevelDescriptions();
        if (levelDescs != null) {
            topic.setBeginnerDesc(levelDescs.getOrDefault("BEGINNER", ""));
            topic.setIntermediateDesc(levelDescs.getOrDefault("INTERMEDIATE", ""));
            topic.setAdvancedDesc(levelDescs.getOrDefault("ADVANCED", ""));
        }

        topic.getLessons().clear();
        if (topic.getId() != null) {
            topicRepository.flush();
        }
        if (dto.getLessons() != null) {
            int idx = 1;
            for (TypingLessonDTO lDto : dto.getLessons()) {
                String lessonSlug = sanitizeSlug(lDto.getSlug(), lDto.getTitle() + "-" + idx);
                TypingLesson lesson = TypingLesson.builder()
                        .topic(topic)
                        .slug(lessonSlug)
                        .title(safe(lDto.getTitle(), "Bài học " + idx))
                        .levelGroup(normalizeGroup(lDto.getGroup()))
                        .cefrLevel(normalizeCefr(lDto.getCefr()))
                        .sortOrder(lDto.getOrder() != null ? lDto.getOrder() : idx)
                        .passAccuracy(lDto.getPassAccuracy() != null ? lDto.getPassAccuracy() : 80)
                        .isPublished(lDto.getIsPublished() != null ? lDto.getIsPublished() : true)
                        .build();

                if (lDto.getSentences() != null) {
                    int sIdx = 1;
                    for (TypingSentenceDTO sDto : lDto.getSentences()) {
                        if (sDto.getEn() == null || sDto.getEn().isBlank()) continue;
                        TypingSentence sentence = TypingSentence.builder()
                                .lesson(lesson)
                                .sortOrder(sDto.getOrder() != null ? sDto.getOrder() : sIdx)
                                .contentEn(sDto.getEn().trim())
                                .meaningVi(safe(sDto.getVi(), ""))
                                .contextNote(safe(sDto.getContext(), ""))
                                .highlightChunk(safe(sDto.getChunk(), ""))
                                .grammarNote(safe(sDto.getNote(), ""))
                                .audioUrl(sDto.getAudioUrl())
                                .partNumber(sDto.getPartNumber() != null ? sDto.getPartNumber() : 1)
                                .partTitle(sDto.getPartTitle() != null ? sDto.getPartTitle().trim() : null)
                                .grammarStt(sDto.getGrammarStt() != null ? sDto.getGrammarStt().trim() : null)
                                .grammarTitle(sDto.getGrammarTitle() != null ? sDto.getGrammarTitle().trim() : null)
                                .alternatives(sDto.getAlternatives() != null ? sDto.getAlternatives() : new ArrayList<>())
                                .build();
                        lesson.getSentences().add(sentence);
                        sIdx++;
                    }
                }
                topic.getLessons().add(lesson);
                idx++;
            }
        }

        TypingTopic saved = topicRepository.save(topic);
        return toDto(saved, false, Map.of());
    }

    @Override
    @Transactional
    public TypingTopicDTO togglePublishTopic(String slug) {
        TypingTopic topic = topicRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề"));
        topic.setIsPublished(!Boolean.TRUE.equals(topic.getIsPublished()));
        return toDto(topicRepository.save(topic), false, Map.of());
    }

    @Override
    @Transactional
    public void deleteTopic(String slug) {
        TypingTopic topic = topicRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề"));
        topicRepository.delete(topic);
    }

    private Map<Long, UserTypingLessonProgress> loadProgressMap(UUID userId) {
        if (userId == null) return Map.of();
        Map<Long, UserTypingLessonProgress> map = new HashMap<>();
        for (UserTypingLessonProgress p : progressRepository.findAllByUserId(userId)) {
            map.put(p.getLessonId(), p);
        }
        return map;
    }

    private TypingTopicDTO toDto(TypingTopic topic, boolean publishedOnly, Map<Long, UserTypingLessonProgress> progressMap) {
        Map<String, String> levelDescs = new LinkedHashMap<>();
        levelDescs.put("BEGINNER", safe(topic.getBeginnerDesc(), "Những tình huống cơ bản hằng ngày"));
        levelDescs.put("INTERMEDIATE", safe(topic.getIntermediateDesc(), "Giao tiếp tự nhiên và xử lý tình huống"));
        levelDescs.put("ADVANCED", safe(topic.getAdvancedDesc(), "Diễn đạt chuyên sâu và tự nhiên"));

        List<TypingLessonDTO> lessonDtos = new ArrayList<>();
        for (TypingLesson lesson : topic.getLessons()) {
            if (publishedOnly && !Boolean.TRUE.equals(lesson.getIsPublished())) continue;
            UserTypingLessonProgress prog = progressMap.get(lesson.getId());

            List<TypingSentenceDTO> sentenceDtos = lesson.getSentences().stream()
                    .map(s -> TypingSentenceDTO.builder()
                            .id(s.getId())
                            .order(s.getSortOrder())
                            .en(s.getContentEn())
                            .vi(s.getMeaningVi())
                            .context(s.getContextNote())
                            .chunk(s.getHighlightChunk())
                            .note(s.getGrammarNote())
                            .audioUrl(s.getAudioUrl())
                            .partNumber(s.getPartNumber() != null ? s.getPartNumber() : 1)
                            .partTitle(s.getPartTitle())
                            .grammarStt(s.getGrammarStt())
                            .grammarTitle(s.getGrammarTitle())
                            .alternatives(s.getAlternatives() != null ? s.getAlternatives() : List.of())
                            .build())
                    .toList();

            lessonDtos.add(TypingLessonDTO.builder()
                    .id(lesson.getId())
                    .slug(lesson.getSlug())
                    .title(lesson.getTitle())
                    .group(lesson.getLevelGroup())
                    .cefr(lesson.getCefrLevel())
                    .order(lesson.getSortOrder())
                    .passAccuracy(lesson.getPassAccuracy())
                    .isPublished(lesson.getIsPublished())
                    .done(prog != null && Boolean.TRUE.equals(prog.getIsCompleted()))
                    .bestTestAccuracy(prog != null ? prog.getBestTestAccuracy() : 0)
                    .sentences(sentenceDtos)
                    .build());
        }

        return TypingTopicDTO.builder()
                .id(topic.getId())
                .slug(topic.getSlug())
                .title(topic.getTitle())
                .titleVi(topic.getTitleVi())
                .description(topic.getDescription())
                .iconKey(topic.getIconKey())
                .levelDescriptions(levelDescs)
                .sortOrder(topic.getSortOrder())
                .isPublished(topic.getIsPublished())
                .lessons(lessonDtos)
                .build();
    }

    private String sanitizeSlug(String raw, String fallbackTitle) {
        String source = (raw != null && !raw.isBlank()) ? raw : (fallbackTitle != null ? fallbackTitle : "topic");
        String slug = source.trim().toLowerCase()
                .replaceAll("[^a-z0-9\\-_]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "item-" + System.currentTimeMillis() : slug;
    }

    private String normalizeGroup(String group) {
        if (group == null) return "BEGINNER";
        String g = group.trim().toUpperCase();
        if ("INTERMEDIATE".equals(g) || "ADVANCED".equals(g)) return g;
        return "BEGINNER";
    }

    private String normalizeCefr(String cefr) {
        if (cefr == null) return "A1";
        String c = cefr.trim().toUpperCase();
        return switch (c) {
            case "A1", "A2", "B1", "B2", "C1", "C2" -> c;
            default -> "A1";
        };
    }

    private String safe(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
