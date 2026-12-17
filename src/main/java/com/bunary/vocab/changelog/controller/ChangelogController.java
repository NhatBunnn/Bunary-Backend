package com.bunary.vocab.changelog.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.changelog.dto.ChangelogResponseDTO;
import com.bunary.vocab.changelog.service.ChangelogService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/changelogs")
@RequiredArgsConstructor
public class ChangelogController {

    private final ChangelogService changelogService;

    @GetMapping
    public ResponseEntity<?> getPublicChangelogs() {
        List<ChangelogResponseDTO> releases = changelogService.getPublicReleases();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy lịch sử cập nhật thành công")
                .data(releases)
                .build());
    }
}
