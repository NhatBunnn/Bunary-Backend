package com.bunary.vocab.learning.dto.response;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiStoryResDTO {
    private Long id;
    private Long wordSetId;
    private String title;
    private String storyEn;
    private String storyVi;
    private String highlightWords;
    private String style;
    private String characterDesc;
    private String gridImageUrl;
    private List<SceneDTO> scenes;
    private Integer likesCount;
    private Instant createdAt;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SceneDTO {
        private String prompt;
        private String caption;
        private String captionVi;
    }
}
