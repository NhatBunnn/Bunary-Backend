package com.bunary.vocab.changelog.dto;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangelogRequestDTO {
    private String version;
    private String title;
    private String summary;
    private String contentHtml;
    private String coverImageUrl;
    private LocalDate releaseDate;
    private Boolean isLatest;
    private Boolean published;
    private List<ChangelogItemDTO> changes;
}
