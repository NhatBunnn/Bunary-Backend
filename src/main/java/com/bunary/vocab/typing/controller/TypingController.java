package com.bunary.vocab.typing.controller;

import java.util.List;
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
import com.bunary.vocab.typing.dto.TypingAiGenerateRequest;
import com.bunary.vocab.typing.dto.TypingAiGenerateResponse;
import com.bunary.vocab.typing.dto.TypingAttemptRequest;
import com.bunary.vocab.typing.dto.TypingAttemptResponse;
import com.bunary.vocab.typing.dto.TypingTopicDTO;
import com.bunary.vocab.typing.service.TypingAiService;
import com.bunary.vocab.typing.service.TypingService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TypingController {

    private final TypingService typingService;
    private final TypingAiService typingAiService;
    private final SecurityUtil securityUtil;

    // --- Public / User endpoints ---

    @GetMapping("/typing/topics")
    public ResponseEntity<SuccessReponseDTO<List<TypingTopicDTO>>> getPublishedTopics() {
        UUID userId = resolveCurrentUserIdOrNull();
        return ResponseEntity.ok(SuccessReponseDTO.<List<TypingTopicDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(typingService.getPublishedTopics(userId))
                .build());
    }

    @GetMapping("/typing/topics/{slug}")
    public ResponseEntity<SuccessReponseDTO<TypingTopicDTO>> getPublishedTopicDetail(
            @PathVariable String slug) {
        UUID userId = resolveCurrentUserIdOrNull();
        return ResponseEntity.ok(SuccessReponseDTO.<TypingTopicDTO>builder()
                .statusCode(200)
                .message("Successfully")
                .data(typingService.getPublishedTopicBySlug(slug, userId))
                .build());
    }

    @PostMapping("/typing/attempts")
    public ResponseEntity<SuccessReponseDTO<TypingAttemptResponse>> submitAttempt(
            @RequestBody TypingAttemptRequest request) {
        UUID userId = securityUtil.getCurrentUserId();
        return ResponseEntity.ok(SuccessReponseDTO.<TypingAttemptResponse>builder()
                .statusCode(200)
                .message("Đã lưu kết quả luyện gõ")
                .data(typingService.submitAttempt(userId, request))
                .build());
    }

    // --- Admin CMS endpoints ---

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/typing/topics")
    public ResponseEntity<SuccessReponseDTO<List<TypingTopicDTO>>> getAllTopicsAdmin() {
        return ResponseEntity.ok(SuccessReponseDTO.<List<TypingTopicDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(typingService.getAllTopicsForAdmin())
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/typing/topics")
    public ResponseEntity<SuccessReponseDTO<TypingTopicDTO>> createTopic(
            @RequestBody TypingTopicDTO dto) {
        TypingTopicDTO saved = typingService.upsertTopic(dto.getSlug(), dto);
        return ResponseEntity.status(201).body(SuccessReponseDTO.<TypingTopicDTO>builder()
                .statusCode(201)
                .message("Tạo chủ đề luyện gõ thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/typing/topics/{slug}")
    public ResponseEntity<SuccessReponseDTO<TypingTopicDTO>> updateTopic(
            @PathVariable String slug,
            @RequestBody TypingTopicDTO dto) {
        TypingTopicDTO saved = typingService.upsertTopic(slug, dto);
        return ResponseEntity.ok(SuccessReponseDTO.<TypingTopicDTO>builder()
                .statusCode(200)
                .message("Cập nhật chủ đề luyện gõ thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/admin/typing/topics/{slug}/publish")
    public ResponseEntity<SuccessReponseDTO<TypingTopicDTO>> togglePublish(
            @PathVariable String slug) {
        return ResponseEntity.ok(SuccessReponseDTO.<TypingTopicDTO>builder()
                .statusCode(200)
                .message("Đã cập nhật trạng thái xuất bản")
                .data(typingService.togglePublishTopic(slug))
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/typing/topics/{slug}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteTopic(@PathVariable String slug) {
        typingService.deleteTopic(slug);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã xóa chủ đề luyện gõ")
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/typing/ai/generate-sentences")
    public ResponseEntity<SuccessReponseDTO<TypingAiGenerateResponse>> generateSentences(
            @RequestBody TypingAiGenerateRequest request) {
        return ResponseEntity.ok(SuccessReponseDTO.<TypingAiGenerateResponse>builder()
                .statusCode(200)
                .message("AI đã tạo danh sách câu luyện gõ")
                .data(typingAiService.generateSentences(request))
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
