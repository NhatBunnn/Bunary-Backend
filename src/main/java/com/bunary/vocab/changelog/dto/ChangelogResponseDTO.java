package com.bunary.vocab.changelog.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangelogResponseDTO {
    private UUID id;
    private String version;
    private String title;
    private String summary;
    private String contentHtml;
    private String coverImageUrl;
    private LocalDate releaseDate;
    private boolean isLatest;
    private boolean published;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ChangelogItemDTO> changes;
}
