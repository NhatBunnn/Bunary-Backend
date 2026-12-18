package com.bunary.vocab.typing.dto;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingTopicDTO {
    private Long id;
    private String slug;
    private String title;
    private String titleVi;
    private String description;
    private String iconKey;
    private Map<String, String> levelDescriptions;
    private Integer sortOrder;
    private Boolean isPublished;
    private List<TypingLessonDTO> lessons;
}
