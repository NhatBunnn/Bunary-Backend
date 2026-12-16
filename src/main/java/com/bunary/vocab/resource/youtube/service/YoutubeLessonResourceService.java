package com.bunary.vocab.resource.youtube.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.resource.youtube.dto.request.YoutubeLessonImportReq;
import com.bunary.vocab.resource.youtube.dto.response.YoutubeLessonBatchImportRes;
import com.bunary.vocab.resource.youtube.dto.response.YoutubeLessonDetailRes;
import com.bunary.vocab.resource.youtube.dto.response.YoutubeLessonSummaryRes;

public interface YoutubeLessonResourceService {

    Page<YoutubeLessonSummaryRes> getLessons(String keyword, String level, String topic, Pageable pageable);

    YoutubeLessonDetailRes getLessonDetail(Long id);

    YoutubeLessonSummaryRes importLesson(YoutubeLessonImportReq req);

    YoutubeLessonBatchImportRes importBatch(List<YoutubeLessonImportReq> items);

    void deleteLesson(Long id);
}
