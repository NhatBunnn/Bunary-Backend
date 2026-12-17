package com.bunary.vocab.changelog.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.changelog.dto.ChangelogRequestDTO;
import com.bunary.vocab.changelog.dto.ChangelogResponseDTO;
import com.bunary.vocab.changelog.service.ChangelogService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/changelogs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminChangelogController {

    private final ChangelogService changelogService;
    private final SecurityUtil securityUtil;

    @GetMapping
    public ResponseEntity<?> getAllChangelogs() {
        List<ChangelogResponseDTO> releases = changelogService.getAllReleasesForAdmin();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy danh sách lịch sử cập nhật thành công")
                .data(releases)
                .build());
    }

    @PostMapping
    public ResponseEntity<?> createChangelog(@RequestBody ChangelogRequestDTO request) {
        UUID adminId = securityUtil.getCurrentUserId();
        ChangelogResponseDTO created = changelogService.createRelease(request, adminId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Tạo bản cập nhật thành công")
                .data(created)
                .build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateChangelog(
            @PathVariable UUID id,
            @RequestBody ChangelogRequestDTO request) {
        ChangelogResponseDTO updated = changelogService.updateRelease(id, request);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Cập nhật bản phát hành thành công")
                .data(updated)
                .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteChangelog(@PathVariable UUID id) {
        changelogService.deleteRelease(id);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Đã xóa bản cập nhật")
                .build());
    }

    @PostMapping(value = "/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadImage(@RequestPart("file") MultipartFile file) {
        Map<String, Object> uploaded = changelogService.uploadChangelogImage(file);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Tải ảnh lên thành công")
                .data(uploaded)
                .build());
    }
}
