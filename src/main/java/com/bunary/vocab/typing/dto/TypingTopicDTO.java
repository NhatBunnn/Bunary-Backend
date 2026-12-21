package com.bunary.vocab.typing.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private UUID ownerId;
    private String authorName;
    private String visibility; // SYSTEM | PUBLIC | PRIVATE
    private Boolean isOwner;
    private Double ratingAvg;
    private Integer ratingCount;
    private List<TypingLessonDTO> lessons;
}
