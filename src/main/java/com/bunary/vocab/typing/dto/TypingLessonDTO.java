package com.bunary.vocab.typing.dto;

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
public class TypingLessonDTO {
    private Long id;
    private String slug;
    private String title;
    private String group; // BEGINNER | INTERMEDIATE | ADVANCED
    private String cefr;  // A1 | A2 | B1 | B2 | C1 | C2
    private Integer order;
    private Integer passAccuracy;
    private Boolean isPublished;
    private Long targetTopicId;
    private String topicSlug;
    private UUID ownerId;
    private String authorName;
    private String visibility; // SYSTEM | PUBLIC | PRIVATE
    private Boolean isOwner;
    private Double ratingAvg;
    private Integer ratingCount;
    private Boolean done;
    private Integer bestTestAccuracy;
    private List<TypingSentenceDTO> sentences;
}
