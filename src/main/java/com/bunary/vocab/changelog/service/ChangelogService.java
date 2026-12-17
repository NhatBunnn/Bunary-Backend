package com.bunary.vocab.changelog.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.changelog.dto.ChangelogItemDTO;
import com.bunary.vocab.changelog.dto.ChangelogRequestDTO;
import com.bunary.vocab.changelog.dto.ChangelogResponseDTO;
import com.bunary.vocab.changelog.model.ChangelogItem;
import com.bunary.vocab.changelog.model.ChangelogItemType;
import com.bunary.vocab.changelog.model.ChangelogRelease;
import com.bunary.vocab.changelog.repository.ChangelogReleaseRepository;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.media.dto.ProcessedImage;
import com.bunary.vocab.media.model.enums.MediaUsageType;
import com.bunary.vocab.media.service.CloudflareR2Service;
import com.bunary.vocab.media.service.CloudflareR2Service.R2UploadResult;
import com.bunary.vocab.media.service.ImageProcessingService;
import com.bunary.vocab.media.service.impl.CloudinaryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChangelogService {

    private final ChangelogReleaseRepository releaseRepository;
    private final ImageProcessingService imageProcessingService;
    private final CloudflareR2Service cloudflareR2Service;
    private final CloudinaryService cloudinaryService;

    @Transactional(readOnly = true)
    public List<ChangelogResponseDTO> getPublicReleases() {
        return releaseRepository.findByPublishedTrueOrderByReleaseDateDescCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChangelogResponseDTO> getAllReleasesForAdmin() {
        return releaseRepository.findAllByOrderByReleaseDateDescCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ChangelogResponseDTO createRelease(ChangelogRequestDTO request, UUID adminId) {
        validateRequest(request);

        boolean markLatest = Boolean.TRUE.equals(request.getIsLatest());
        if (markLatest) {
            releaseRepository.clearLatestFlags();
        }

        ChangelogRelease release = ChangelogRelease.builder()
                .version(request.getVersion().trim())
                .title(request.getTitle().trim())
                .summary(request.getSummary() != null ? request.getSummary().trim() : "")
                .contentHtml(request.getContentHtml() != null ? request.getContentHtml() : "")
                .coverImageUrl(trimToNull(request.getCoverImageUrl()))
                .releaseDate(request.getReleaseDate() != null ? request.getReleaseDate() : LocalDate.now())
                .isLatest(markLatest)
                .published(request.getPublished() == null || request.getPublished())
                .createdBy(adminId)
                .build();

        applyChanges(release, request.getChanges());
        ChangelogRelease saved = releaseRepository.save(release);
        return toDto(saved);
    }

    @Transactional
    public ChangelogResponseDTO updateRelease(UUID id, ChangelogRequestDTO request) {
        validateRequest(request);

        ChangelogRelease release = releaseRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND, "Không tìm thấy bản cập nhật"));

        boolean markLatest = Boolean.TRUE.equals(request.getIsLatest());
        if (markLatest && !release.isLatest()) {
            releaseRepository.clearLatestFlags();
        }

        release.setVersion(request.getVersion().trim());
        release.setTitle(request.getTitle().trim());
        release.setSummary(request.getSummary() != null ? request.getSummary().trim() : "");
        release.setContentHtml(request.getContentHtml() != null ? request.getContentHtml() : "");
        release.setCoverImageUrl(trimToNull(request.getCoverImageUrl()));
        release.setReleaseDate(request.getReleaseDate() != null ? request.getReleaseDate() : release.getReleaseDate());
        release.setLatest(markLatest);
        if (request.getPublished() != null) {
            release.setPublished(request.getPublished());
        }

        release.getChanges().clear();
        applyChanges(release, request.getChanges());

        ChangelogRelease saved = releaseRepository.save(release);
        return toDto(saved);
    }

    @Transactional
    public void deleteRelease(UUID id) {
        if (!releaseRepository.existsById(id)) {
            throw new ApiException(ErrorCode.ID_NOT_FOUND, "Không tìm thấy bản cập nhật");
        }
        releaseRepository.deleteById(id);
    }

    /**
     * Validates, strips EXIF, resizes, encodes to WebP, and uploads to Cloudflare R2
     * (with automatic fallback to Cloudinary if R2 is unavailable).
     */
    public Map<String, Object> uploadChangelogImage(MultipartFile file) {
        ProcessedImage processed = imageProcessingService.validateAndProcess(file, MediaUsageType.POST_IMAGE);

        String url;
        String provider;
        String storageKey = "changelog/" + UUID.randomUUID() + ".webp";

        try {
            R2UploadResult r2Result = cloudflareR2Service.uploadBytes(
                    processed.bytes(),
                    storageKey,
                    processed.mimeType()
            );
            url = r2Result.publicUrl();
            provider = "CLOUDFLARE_R2";
        } catch (Exception r2Ex) {
            log.warn("Cloudflare R2 upload unavailable for changelog image, falling back to Cloudinary: {}",
                    r2Ex.getMessage());
            url = cloudinaryService.uploadBytes(processed.bytes(), "changelog");
            provider = "CLOUDINARY";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", url);
        result.put("provider", provider);
        result.put("width", processed.width());
        result.put("height", processed.height());
        result.put("sizeBytes", processed.sizeBytes());
        return result;
    }

    private void validateRequest(ChangelogRequestDTO request) {
        if (request == null || request.getVersion() == null || request.getVersion().isBlank()) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Phiên bản (version) không được để trống");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Tiêu đề bản cập nhật không được để trống");
        }
    }

    private void applyChanges(ChangelogRelease release, List<ChangelogItemDTO> items) {
        if (items == null) {
            return;
        }
        List<ChangelogItem> entities = new ArrayList<>();
        int index = 0;
        for (ChangelogItemDTO dto : items) {
            if (dto == null || dto.getText() == null || dto.getText().isBlank()) {
                continue;
            }
            ChangelogItemType type = dto.getType() != null ? dto.getType() : ChangelogItemType.FEATURE;
            entities.add(ChangelogItem.builder()
                    .release(release)
                    .type(type)
                    .text(dto.getText().trim())
                    .sortOrder(index++)
                    .build());
        }
        release.getChanges().addAll(entities);
    }

    private ChangelogResponseDTO toDto(ChangelogRelease release) {
        List<ChangelogItemDTO> changeDtos = release.getChanges().stream()
                .map(ch -> ChangelogItemDTO.builder()
                        .type(ch.getType())
                        .text(ch.getText())
                        .build())
                .toList();

        return ChangelogResponseDTO.builder()
                .id(release.getId())
                .version(release.getVersion())
                .title(release.getTitle())
                .summary(release.getSummary())
                .contentHtml(release.getContentHtml())
                .coverImageUrl(release.getCoverImageUrl())
                .releaseDate(release.getReleaseDate())
                .isLatest(release.isLatest())
                .published(release.isPublished())
                .createdAt(release.getCreatedAt())
                .updatedAt(release.getUpdatedAt())
                .changes(changeDtos)
                .build();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
