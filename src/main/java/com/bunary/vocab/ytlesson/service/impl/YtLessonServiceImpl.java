package com.bunary.vocab.ytlesson.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.ytlesson.dto.request.YtLessonImportReq;
import com.bunary.vocab.ytlesson.dto.response.YtLessonBatchImportRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonDetailRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonSummaryRes;
import com.bunary.vocab.ytlesson.model.document.YtLessonTranscript;
import com.bunary.vocab.ytlesson.model.document.YtLessonTranscript.TranscriptSentence;
import com.bunary.vocab.ytlesson.model.entity.YtLesson;
import com.bunary.vocab.ytlesson.repository.YtLessonRepository;
import com.bunary.vocab.ytlesson.repository.YtLessonTranscriptRepository;
import com.bunary.vocab.ytlesson.service.YtLessonService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class YtLessonServiceImpl implements YtLessonService {

    private final YtLessonRepository lessonRepository;
    private final YtLessonTranscriptRepository transcriptRepository;

    @Override
    public Page<YtLessonSummaryRes> getLessons(String keyword, String level, String topic, Pageable pageable) {
        return lessonRepository.searchPublished(keyword, level, topic, pageable)
                .map(this::toSummaryRes);
    }

    @Override
    public YtLessonDetailRes getLessonDetail(Long id) {
        YtLesson lesson = lessonRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Không tìm thấy bài học YouTube #" + id));

        List<TranscriptSentence> sentences = transcriptRepository.findByLessonId(id)
                .map(YtLessonTranscript::getSentences)
                .orElse(Collections.emptyList());

        return YtLessonDetailRes.builder()
                .id(lesson.getId())
                .youtubeId(lesson.getYoutubeId())
                .title(lesson.getTitle())
                .channelName(lesson.getChannelName())
                .thumbnailUrl(lesson.getThumbnailUrl())
                .durationSeconds(lesson.getDurationSeconds())
                .sentenceCount(lesson.getSentenceCount())
                .level(lesson.getLevel())
                .topic(lesson.getTopic())
                .sentences(sentences)
                .build();
    }

    @Override
    public YtLessonSummaryRes importLesson(YtLessonImportReq req) {
        Optional<YtLesson> existingOpt = lessonRepository.findByYoutubeId(req.getYoutubeId());
        boolean isNew = existingOpt.isEmpty();

        String thumbUrl = (req.getThumbnailUrl() != null && !req.getThumbnailUrl().isBlank())
                ? req.getThumbnailUrl()
                : String.format("https://i.ytimg.com/vi/%s/hqdefault.jpg", req.getYoutubeId());

        YtLesson lesson = existingOpt.orElseGet(YtLesson::new);
        lesson.setYoutubeId(req.getYoutubeId());
        lesson.setTitle(req.getTitle());
        lesson.setChannelName(req.getChannelName());
        lesson.setThumbnailUrl(thumbUrl);
        lesson.setDurationSeconds(req.getDurationSeconds());
        lesson.setSentenceCount(req.getSentences().size());
        lesson.setLevel(req.getLevel());
        lesson.setTopic(req.getTopic());
        lesson.setIsPublished(req.getIsPublished() == null || req.getIsPublished());

        YtLesson savedLesson = lessonRepository.save(lesson);

        try {
            YtLessonTranscript transcript = transcriptRepository.findByLessonId(savedLesson.getId())
                    .orElseGet(YtLessonTranscript::new);
            transcript.setLessonId(savedLesson.getId());
            transcript.setYoutubeId(savedLesson.getYoutubeId());
            transcript.setSentences(req.getSentences());
            transcriptRepository.save(transcript);
        } catch (Exception ex) {
            // Compensating rollback nếu lưu MongoDB thất bại khi tạo mới
            if (isNew) {
                lessonRepository.deleteById(savedLesson.getId());
            }
            throw new ApiException(ErrorCode.INTERNAL_SERVER_ERROR, "Lỗi lưu transcript vào MongoDB: " + ex.getMessage());
        }

        return toSummaryRes(savedLesson);
    }

    @Override
    public YtLessonBatchImportRes importBatch(List<YtLessonImportReq> items) {
        int created = 0;
        int updated = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        for (YtLessonImportReq item : items) {
            try {
                boolean existed = lessonRepository.findByYoutubeId(item.getYoutubeId()).isPresent();
                importLesson(item);
                if (existed) updated++;
                else created++;
            } catch (Exception ex) {
                failed++;
                errors.add(item.getYoutubeId() + ": " + ex.getMessage());
                log.warn("Failed to import youtube lesson {}", item.getYoutubeId(), ex);
            }
        }

        return YtLessonBatchImportRes.builder()
                .total(items.size())
                .created(created)
                .updated(updated)
                .failed(failed)
                .errors(errors)
                .build();
    }

    @Override
    public void deleteLesson(Long id) {
        if (!lessonRepository.existsById(id)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Không tìm thấy bài học YouTube #" + id);
        }
        transcriptRepository.deleteByLessonId(id);
        lessonRepository.deleteById(id);
    }

    private YtLessonSummaryRes toSummaryRes(YtLesson lesson) {
        return YtLessonSummaryRes.builder()
                .id(lesson.getId())
                .youtubeId(lesson.getYoutubeId())
                .title(lesson.getTitle())
                .channelName(lesson.getChannelName())
                .thumbnailUrl(lesson.getThumbnailUrl())
                .durationSeconds(lesson.getDurationSeconds())
                .sentenceCount(lesson.getSentenceCount())
                .level(lesson.getLevel())
                .topic(lesson.getTopic())
                .build();
    }
}
