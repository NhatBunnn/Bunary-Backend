package com.bunary.vocab.wordset.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.wordset.dto.request.WordSetTopicRequest;
import com.bunary.vocab.wordset.dto.response.WordSetTopicDTO;
import com.bunary.vocab.wordset.service.WordSetTopicService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WordSetTopicController {

    private final WordSetTopicService wordSetTopicService;
    private final SecurityUtil securityUtil;

    @GetMapping("/wordset-topics/overview")
    public ResponseEntity<SuccessReponseDTO<Map<String, List<WordSetTopicDTO>>>> getOverview() {
        UUID userId = resolveCurrentUserIdOrNull();
        return ResponseEntity.ok(SuccessReponseDTO.<Map<String, List<WordSetTopicDTO>>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(wordSetTopicService.getTopicsOverview(userId))
                .build());
    }

    @GetMapping("/wordset-topics/{topicId}")
    public ResponseEntity<SuccessReponseDTO<WordSetTopicDTO>> getTopicDetail(@PathVariable Long topicId) {
        UUID userId = resolveCurrentUserIdOrNull();
        return ResponseEntity.ok(SuccessReponseDTO.<WordSetTopicDTO>builder()
                .statusCode(200)
                .message("Successfully")
                .data(wordSetTopicService.getTopicDetail(topicId, userId))
                .build());
    }

    @PostMapping("/wordset-topics")
    public ResponseEntity<SuccessReponseDTO<WordSetTopicDTO>> createTopic(
            @RequestBody WordSetTopicRequest request) {
        UUID userId = securityUtil.getCurrentUserId();
        WordSetTopicDTO created = wordSetTopicService.createTopic(userId, request);
        return ResponseEntity.status(201).body(SuccessReponseDTO.<WordSetTopicDTO>builder()
                .statusCode(201)
                .message("Tạo Topic thành công")
                .data(created)
                .build());
    }

    @PostMapping("/wordset-topics/{topicId}/wordsets/{wordSetId}")
    public ResponseEntity<SuccessReponseDTO<Void>> attachWordSet(
            @PathVariable Long topicId,
            @PathVariable Long wordSetId) {
        UUID userId = securityUtil.getCurrentUserId();
        wordSetTopicService.attachWordSet(userId, topicId, wordSetId);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã thêm bộ từ vựng vào Topic")
                .build());
    }

    @DeleteMapping("/wordset-topics/{topicId}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteTopic(@PathVariable Long topicId) {
        UUID userId = securityUtil.getCurrentUserId();
        wordSetTopicService.deleteTopic(userId, topicId);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã xóa Topic")
                .build());
    }

    // --- Admin CMS endpoints ---

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/wordset-topics")
    public ResponseEntity<SuccessReponseDTO<List<WordSetTopicDTO>>> getSystemTopicsAdmin() {
        return ResponseEntity.ok(SuccessReponseDTO.<List<WordSetTopicDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(wordSetTopicService.getSystemTopicsForAdmin())
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/wordset-topics")
    public ResponseEntity<SuccessReponseDTO<WordSetTopicDTO>> createSystemTopic(
            @RequestBody WordSetTopicDTO dto) {
        UUID adminId = resolveCurrentUserIdOrNull();
        WordSetTopicDTO saved = wordSetTopicService.upsertSystemTopic(null, dto, adminId);
        return ResponseEntity.status(201).body(SuccessReponseDTO.<WordSetTopicDTO>builder()
                .statusCode(201)
                .message("Tạo Topic hệ thống thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/wordset-topics/{topicId}")
    public ResponseEntity<SuccessReponseDTO<WordSetTopicDTO>> updateSystemTopic(
            @PathVariable Long topicId,
            @RequestBody WordSetTopicDTO dto) {
        UUID adminId = resolveCurrentUserIdOrNull();
        WordSetTopicDTO saved = wordSetTopicService.upsertSystemTopic(topicId, dto, adminId);
        return ResponseEntity.ok(SuccessReponseDTO.<WordSetTopicDTO>builder()
                .statusCode(200)
                .message("Cập nhật Topic hệ thống thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/wordset-topics/{topicId}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteSystemTopic(@PathVariable Long topicId) {
        wordSetTopicService.deleteSystemTopic(topicId);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã xóa Topic hệ thống")
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/admin/wordsets/{wordSetId}/toggle-system")
    public ResponseEntity<SuccessReponseDTO<Boolean>> toggleWordSetSystem(@PathVariable Long wordSetId) {
        boolean isSystem = wordSetTopicService.toggleWordSetSystemFlag(wordSetId);
        return ResponseEntity.ok(SuccessReponseDTO.<Boolean>builder()
                .statusCode(200)
                .message("Đã cập nhật trạng thái hệ thống")
                .data(isSystem)
                .build());
    }

    private UUID resolveCurrentUserIdOrNull() {
        try {
            return securityUtil.getCurrentUser()
                    .map(UUID::fromString)
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}
