package com.bunary.vocab.typing.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import com.bunary.vocab.typing.dto.TypingUgcOverviewDTO;
import com.bunary.vocab.typing.model.TypingLesson;
import com.bunary.vocab.typing.model.TypingSentence;
import com.bunary.vocab.typing.model.TypingTopic;
import com.bunary.vocab.typing.model.UserTypingLessonProgress;
import com.bunary.vocab.typing.repository.TypingLessonRepository;
import com.bunary.vocab.typing.repository.TypingTopicRepository;
import com.bunary.vocab.typing.repository.UserTypingLessonProgressRepository;
import com.bunary.vocab.typing.service.TypingService;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TypingServiceImpl implements TypingService {

    private static final int MAX_USER_TOPICS = 50;
    private static final int MAX_USER_LESSONS = 100;
    private static final int MAX_SENTENCES_PER_LESSON = 100;

    private final TypingTopicRepository topicRepository;
    private final TypingLessonRepository lessonRepository;
    private final UserTypingLessonProgressRepository progressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TypingTopicDTO> getPublishedTopics(UUID userId) {
        Map<Long, UserTypingLessonProgress> progressMap = loadProgressMap(userId);
        return topicRepository.findAllByOwnerIdIsNullAndIsPublishedTrueOrderBySortOrderAscIdAsc()
                .stream()
                .map(topic -> toDto(topic, true, progressMap, userId, Map.of()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TypingTopicDTO getPublishedTopicBySlug(String slug, UUID userId) {
        TypingTopic topic = topicRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề luyện gõ"));

        if (topic.getOwnerId() == null) {
            if (!Boolean.TRUE.equals(topic.getIsPublished())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề luyện gõ");
            }
        } else {
            boolean isOwner = userId != null && topic.getOwnerId().equals(userId);
            if (!"PUBLIC".equalsIgnoreCase(topic.getVisibility()) && !isOwner) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem chủ đề riêng tư này");
            }
        }

        Map<UUID, String> authorNames = resolveAuthorNames(
                topic.getOwnerId() != null ? List.of(topic.getOwnerId()) : List.of()
        );
        return toDto(topic, topic.getOwnerId() == null, loadProgressMap(userId), userId, authorNames);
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
    public TypingUgcOverviewDTO getUgcOverview(UUID userId) {
        Map<Long, TypingTopic> topicMap = new LinkedHashMap<>();
        if (userId != null) {
            for (TypingTopic t : topicRepository.findAllByOwnerIdOrderByIdDesc(userId)) {
                topicMap.put(t.getId(), t);
            }
        }
        for (TypingTopic t : topicRepository.findAllByOwnerIdIsNotNullAndVisibilityOrderByIdDesc("PUBLIC")) {
            topicMap.putIfAbsent(t.getId(), t);
        }

        Map<Long, TypingLesson> lessonMap = new LinkedHashMap<>();
        if (userId != null) {
            for (TypingLesson l : lessonRepository.findAllByTopicIsNullAndOwnerIdOrderByIdDesc(userId)) {
                lessonMap.put(l.getId(), l);
            }
        }
        for (TypingLesson l : lessonRepository.findAllByTopicIsNullAndVisibilityOrderByIdDesc("PUBLIC")) {
            lessonMap.putIfAbsent(l.getId(), l);
        }

        Set<UUID> authorIds = new HashSet<>();
        topicMap.values().forEach(t -> {
            if (t.getOwnerId() != null) authorIds.add(t.getOwnerId());
        });
        lessonMap.values().forEach(l -> {
            if (l.getOwnerId() != null) authorIds.add(l.getOwnerId());
        });

        Map<UUID, String> authorNames = resolveAuthorNames(authorIds);
        Map<Long, UserTypingLessonProgress> progressMap = loadProgressMap(userId);

        List<TypingTopicDTO> topicDtos = topicMap.values().stream()
                .map(t -> toDto(t, false, progressMap, userId, authorNames))
                .toList();

        List<TypingLessonDTO> lessonDtos = lessonMap.values().stream()
                .map(l -> toLessonDto(l, progressMap, userId, authorNames))
                .toList();

        return TypingUgcOverviewDTO.builder()
                .topics(topicDtos)
                .standaloneLessons(lessonDtos)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TypingLessonDTO getStandaloneLessonBySlug(String slug, UUID userId) {
        TypingLesson lesson = lessonRepository.findBySlugAndTopicIsNull(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));

        boolean isOwner = userId != null && lesson.getOwnerId() != null && lesson.getOwnerId().equals(userId);
        if (!"PUBLIC".equalsIgnoreCase(lesson.getVisibility()) && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem bài học riêng tư này");
        }

        Map<UUID, String> authorNames = resolveAuthorNames(
                lesson.getOwnerId() != null ? List.of(lesson.getOwnerId()) : List.of()
        );
        return toLessonDto(lesson, loadProgressMap(userId), userId, authorNames);
    }

    @Override
    @Transactional
    public TypingTopicDTO createUserTopic(UUID userId, TypingTopicDTO dto) {
        if (topicRepository.countByOwnerId(userId) >= MAX_USER_TOPICS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Bạn đã đạt giới hạn tối đa " + MAX_USER_TOPICS + " Topic tự tạo.");
        }
        String title = safe(dto.getTitle(), "");
        if (title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên Topic không được để trống");
        }

        String visibility = normalizeVisibility(dto.getVisibility());
        String slug = buildUniqueTopicSlug(title);

        TypingTopic topic = TypingTopic.builder()
                .slug(slug)
                .title(title)
                .titleVi(safe(dto.getTitleVi(), "Chủ đề tự tạo"))
                .description(safe(dto.getDescription(), "Chủ đề luyện viết do người dùng tạo."))
                .iconKey(safe(dto.getIconKey(), "laptop"))
                .beginnerDesc("Bài cơ bản trong chủ đề")
                .intermediateDesc("Bài trung cấp trong chủ đề")
                .advancedDesc("Bài nâng cao trong chủ đề")
                .sortOrder(0)
                .isPublished(true)
                .ownerId(userId)
                .visibility(visibility)
                .build();

        if (dto.getLessons() != null) {
            int idx = 1;
            for (TypingLessonDTO lDto : dto.getLessons()) {
                if (lDto.getTitle() == null || lDto.getTitle().isBlank()) continue;
                TypingLesson lesson = buildUserLessonEntity(topic, userId, visibility, lDto, idx);
                topic.getLessons().add(lesson);
                idx++;
            }
        }

        TypingTopic saved = topicRepository.save(topic);
        Map<UUID, String> authorNames = resolveAuthorNames(List.of(userId));
        return toDto(saved, false, Map.of(), userId, authorNames);
    }

    @Override
    @Transactional
    public TypingLessonDTO createUserLesson(UUID userId, TypingLessonDTO dto) {
        if (lessonRepository.countByOwnerId(userId) >= MAX_USER_LESSONS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Bạn đã đạt giới hạn tối đa " + MAX_USER_LESSONS + " bài học tự tạo.");
        }
        String title = safe(dto.getTitle(), "");
        if (title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên bài học không được để trống");
        }
        if (dto.getSentences() == null || dto.getSentences().stream().noneMatch(s -> s.getEn() != null && !s.getEn().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bài học phải có ít nhất 1 câu tiếng Anh");
        }

        TypingTopic parentTopic = null;
        String visibility = normalizeVisibility(dto.getVisibility());
        int order = 1;

        if (dto.getTargetTopicId() != null) {
            parentTopic = topicRepository.findById(dto.getTargetTopicId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic đích"));
            if (!userId.equals(parentTopic.getOwnerId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không phải chủ sở hữu Topic này");
            }
            visibility = parentTopic.getVisibility();
            order = parentTopic.getLessons().size() + 1;
        }

        TypingLesson lesson = buildUserLessonEntity(parentTopic, userId, visibility, dto, order);
        TypingLesson saved = lessonRepository.save(lesson);
        Map<UUID, String> authorNames = resolveAuthorNames(List.of(userId));
        return toLessonDto(saved, Map.of(), userId, authorNames);
    }

    @Override
    @Transactional
    public void deleteUserTopic(UUID userId, Long topicId) {
        TypingTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));
        if (!userId.equals(topic.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xoá Topic này");
        }
        topicRepository.delete(topic);
    }

    @Override
    @Transactional
    public void deleteUserLesson(UUID userId, Long lessonId) {
        TypingLesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));
        if (!userId.equals(lesson.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xoá bài học này");
        }
        lessonRepository.delete(lesson);
    }

    @Override
    @Transactional
    public TypingTopicDTO toggleUserTopicVisibility(UUID userId, Long topicId) {
        TypingTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));
        if (!userId.equals(topic.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền sửa Topic này");
        }
        String nextVis = "PUBLIC".equalsIgnoreCase(topic.getVisibility()) ? "PRIVATE" : "PUBLIC";
        topic.setVisibility(nextVis);
        for (TypingLesson l : topic.getLessons()) {
            l.setVisibility(nextVis);
        }
        TypingTopic saved = topicRepository.save(topic);
        return toDto(saved, false, loadProgressMap(userId), userId, resolveAuthorNames(List.of(userId)));
    }

    @Override
    @Transactional
    public TypingLessonDTO toggleUserLessonVisibility(UUID userId, Long lessonId) {
        TypingLesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));
        if (!userId.equals(lesson.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền sửa bài học này");
        }
        String nextVis = "PUBLIC".equalsIgnoreCase(lesson.getVisibility()) ? "PRIVATE" : "PUBLIC";
        lesson.setVisibility(nextVis);
        TypingLesson saved = lessonRepository.save(lesson);
        return toLessonDto(saved, loadProgressMap(userId), userId, resolveAuthorNames(List.of(userId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TypingTopicDTO> getAllTopicsForAdmin() {
        return topicRepository.findAllByOrderBySortOrderAscIdAsc()
                .stream()
                .map(topic -> toDto(topic, false, Map.of(), null, Map.of()))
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
        return toDto(saved, false, Map.of(), null, Map.of());
    }

    @Override
    @Transactional
    public TypingTopicDTO togglePublishTopic(String slug) {
        TypingTopic topic = topicRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề"));
        topic.setIsPublished(!Boolean.TRUE.equals(topic.getIsPublished()));
        return toDto(topicRepository.save(topic), false, Map.of(), null, Map.of());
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

    private TypingTopicDTO toDto(
            TypingTopic topic,
            boolean publishedOnly,
            Map<Long, UserTypingLessonProgress> progressMap,
            UUID currentUserId,
            Map<UUID, String> authorNames) {
        Map<String, String> levelDescs = new LinkedHashMap<>();
        levelDescs.put("BEGINNER", safe(topic.getBeginnerDesc(), "Những tình huống cơ bản hằng ngày"));
        levelDescs.put("INTERMEDIATE", safe(topic.getIntermediateDesc(), "Giao tiếp tự nhiên và xử lý tình huống"));
        levelDescs.put("ADVANCED", safe(topic.getAdvancedDesc(), "Diễn đạt chuyên sâu và tự nhiên"));

        List<TypingLessonDTO> lessonDtos = new ArrayList<>();
        for (TypingLesson lesson : topic.getLessons()) {
            if (publishedOnly && !Boolean.TRUE.equals(lesson.getIsPublished())) continue;
            lessonDtos.add(toLessonDto(lesson, progressMap, currentUserId, authorNames));
        }

        boolean isOwner = currentUserId != null && topic.getOwnerId() != null && topic.getOwnerId().equals(currentUserId);
        String authorName = topic.getOwnerId() == null
                ? "Bunary"
                : (isOwner ? "Bạn" : authorNames.getOrDefault(topic.getOwnerId(), "Người dùng"));

        int totalRatingCount = 0;
        double weightedRatingSum = 0.0;
        for (TypingLessonDTO lDto : lessonDtos) {
            int lCount = lDto.getRatingCount() != null ? lDto.getRatingCount() : 0;
            double lAvg = lDto.getRatingAvg() != null ? lDto.getRatingAvg() : 0.0;
            if (lCount > 0) {
                totalRatingCount += lCount;
                weightedRatingSum += lAvg * lCount;
            }
        }
        double topicRatingAvg = totalRatingCount > 0
                ? Math.round((weightedRatingSum / totalRatingCount) * 10.0) / 10.0
                : 0.0;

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
                .ownerId(topic.getOwnerId())
                .authorName(authorName)
                .visibility(topic.getVisibility() != null ? topic.getVisibility() : "SYSTEM")
                .isOwner(isOwner)
                .ratingAvg(topicRatingAvg)
                .ratingCount(totalRatingCount)
                .lessons(lessonDtos)
                .build();
    }

    private TypingLessonDTO toLessonDto(
            TypingLesson lesson,
            Map<Long, UserTypingLessonProgress> progressMap,
            UUID currentUserId,
            Map<UUID, String> authorNames) {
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

        boolean isOwner = currentUserId != null && lesson.getOwnerId() != null && lesson.getOwnerId().equals(currentUserId);
        String authorName = lesson.getOwnerId() == null
                ? "Bunary"
                : (isOwner ? "Bạn" : authorNames.getOrDefault(lesson.getOwnerId(), "Người dùng"));

        return TypingLessonDTO.builder()
                .id(lesson.getId())
                .slug(lesson.getSlug())
                .title(lesson.getTitle())
                .group(lesson.getLevelGroup())
                .cefr(lesson.getCefrLevel())
                .order(lesson.getSortOrder())
                .passAccuracy(lesson.getPassAccuracy())
                .isPublished(lesson.getIsPublished())
                .targetTopicId(lesson.getTopic() != null ? lesson.getTopic().getId() : null)
                .topicSlug(lesson.getTopic() != null ? lesson.getTopic().getSlug() : null)
                .ownerId(lesson.getOwnerId())
                .authorName(authorName)
                .visibility(lesson.getVisibility() != null ? lesson.getVisibility() : "SYSTEM")
                .isOwner(isOwner)
                .ratingAvg(lesson.getRatingAvg() != null ? lesson.getRatingAvg() : 0.0)
                .ratingCount(lesson.getRatingCount() != null ? lesson.getRatingCount() : 0)
                .done(prog != null && Boolean.TRUE.equals(prog.getIsCompleted()))
                .bestTestAccuracy(prog != null ? prog.getBestTestAccuracy() : 0)
                .sentences(sentenceDtos)
                .build();
    }

    private TypingLesson buildUserLessonEntity(
            TypingTopic parentTopic,
            UUID userId,
            String visibility,
            TypingLessonDTO lDto,
            int order) {
        String cefr = normalizeCefr(lDto.getCefr());
        String group = (lDto.getGroup() != null && !lDto.getGroup().isBlank())
                ? normalizeGroup(lDto.getGroup())
                : cefrToGroup(cefr);
        String slug = "u-" + sanitizeSlug(lDto.getTitle(), "lesson") + "-" + UUID.randomUUID().toString().substring(0, 6);

        TypingLesson lesson = TypingLesson.builder()
                .topic(parentTopic)
                .slug(slug)
                .title(safe(lDto.getTitle(), "Bài học " + order))
                .levelGroup(group)
                .cefrLevel(cefr)
                .sortOrder(order)
                .passAccuracy(lDto.getPassAccuracy() != null ? lDto.getPassAccuracy() : 80)
                .isPublished(true)
                .ownerId(userId)
                .visibility(visibility)
                .build();

        if (lDto.getSentences() != null) {
            int sIdx = 1;
            for (TypingSentenceDTO sDto : lDto.getSentences()) {
                if (sDto.getEn() == null || sDto.getEn().isBlank()) continue;
                if (sIdx > MAX_SENTENCES_PER_LESSON) break;
                int partNum = sDto.getPartNumber() != null ? Math.max(1, sDto.getPartNumber()) : 1;
                TypingSentence sentence = TypingSentence.builder()
                        .lesson(lesson)
                        .sortOrder(sIdx)
                        .contentEn(sDto.getEn().trim())
                        .meaningVi(safe(sDto.getVi(), ""))
                        .contextNote(safe(sDto.getContext(), ""))
                        .highlightChunk(safe(sDto.getChunk(), ""))
                        .grammarNote(safe(sDto.getNote(), ""))
                        .audioUrl(sDto.getAudioUrl())
                        .partNumber(partNum)
                        .partTitle(sDto.getPartTitle() != null && !sDto.getPartTitle().isBlank()
                                ? sDto.getPartTitle().trim()
                                : "Đoạn " + partNum)
                        .grammarStt(sDto.getGrammarStt() != null && !sDto.getGrammarStt().isBlank()
                                ? sDto.getGrammarStt().trim()
                                : null)
                        .grammarTitle(sDto.getGrammarTitle() != null && !sDto.getGrammarTitle().isBlank()
                                ? sDto.getGrammarTitle().trim()
                                : null)
                        .alternatives(sDto.getAlternatives() != null ? sDto.getAlternatives() : new ArrayList<>())
                        .build();
                lesson.getSentences().add(sentence);
                sIdx++;
            }
        }
        return lesson;
    }

    private Map<UUID, String> resolveAuthorNames(java.util.Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<UUID, String> map = new HashMap<>();
        for (User u : userRepository.findAllById(ids)) {
            String display = safe(u.getFullName(), safe(u.getNickname(), safe(u.getUsername(), "Người dùng")));
            map.put(u.getId(), display);
        }
        return map;
    }

    private String buildUniqueTopicSlug(String title) {
        String base = "u-" + sanitizeSlug(title, "topic") + "-" + UUID.randomUUID().toString().substring(0, 6);
        while (topicRepository.existsBySlug(base)) {
            base = "u-" + sanitizeSlug(title, "topic") + "-" + UUID.randomUUID().toString().substring(0, 6);
        }
        return base;
    }

    private String normalizeVisibility(String vis) {
        if ("PUBLIC".equalsIgnoreCase(vis)) return "PUBLIC";
        return "PRIVATE";
    }

    private String cefrToGroup(String cefr) {
        if ("A1".equals(cefr) || "A2".equals(cefr)) return "BEGINNER";
        if ("C1".equals(cefr) || "C2".equals(cefr)) return "ADVANCED";
        return "INTERMEDIATE";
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
