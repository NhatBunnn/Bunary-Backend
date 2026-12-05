package com.bunary.vocab.ytlesson.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.ytlesson.dto.request.YtLessonImportReq;
import com.bunary.vocab.ytlesson.dto.response.YtLessonBatchImportRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonDetailRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonSummaryRes;

public interface YtLessonService {

    Page<YtLessonSummaryRes> getLessons(String keyword, String level, String topic, Pageable pageable);

    YtLessonDetailRes getLessonDetail(Long id);

    YtLessonSummaryRes importLesson(YtLessonImportReq req);

    YtLessonBatchImportRes importBatch(List<YtLessonImportReq> items);

    void deleteLesson(Long id);
}
