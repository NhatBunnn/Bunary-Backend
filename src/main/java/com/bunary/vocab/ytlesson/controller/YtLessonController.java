package com.bunary.vocab.ytlesson.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.ytlesson.dto.request.YtLessonImportReq;
import com.bunary.vocab.ytlesson.dto.response.YtLessonBatchImportRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonDetailRes;
import com.bunary.vocab.ytlesson.dto.response.YtLessonSummaryRes;
import com.bunary.vocab.ytlesson.service.YtLessonService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/yt-lessons")
@RequiredArgsConstructor
public class YtLessonController {

    private final YtLessonService ytLessonService;

    @GetMapping
    public ResponseEntity<SuccessReponseDTO<Page<YtLessonSummaryRes>>> getLessons(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "level", required = false) String level,
            @RequestParam(value = "topic", required = false) String topic,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "12") int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<YtLessonSummaryRes> data = ytLessonService.getLessons(keyword, level, topic, pageable);
        return ResponseEntity.ok(
                SuccessReponseDTO.<Page<YtLessonSummaryRes>>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessReponseDTO<YtLessonDetailRes>> getLessonDetail(@PathVariable Long id) {
        YtLessonDetailRes data = ytLessonService.getLessonDetail(id);
        return ResponseEntity.ok(
                SuccessReponseDTO.<YtLessonDetailRes>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/import")
    public ResponseEntity<SuccessReponseDTO<YtLessonSummaryRes>> importLesson(
            @Valid @RequestBody YtLessonImportReq req) {
        YtLessonSummaryRes data = ytLessonService.importLesson(req);
        return ResponseEntity.status(201).body(
                SuccessReponseDTO.<YtLessonSummaryRes>builder()
                        .statusCode(201)
                        .message("Import bài học YouTube thành công")
                        .data(data)
                        .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/import/batch")
    public ResponseEntity<SuccessReponseDTO<YtLessonBatchImportRes>> importBatch(
            @Valid @RequestBody List<@Valid YtLessonImportReq> items) {
        YtLessonBatchImportRes data = ytLessonService.importBatch(items);
        return ResponseEntity.status(201).body(
                SuccessReponseDTO.<YtLessonBatchImportRes>builder()
                        .statusCode(201)
                        .message("Batch import hoàn tất")
                        .data(data)
                        .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteLesson(@PathVariable Long id) {
        ytLessonService.deleteLesson(id);
        return ResponseEntity.ok(
                SuccessReponseDTO.<Void>builder()
                        .statusCode(200)
                        .message("Xóa bài học YouTube thành công")
                        .build());
    }
}
