package com.bunary.vocab.wordset.dto.response;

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
public class WordSetTopicDTO {
    private Long id;
    private String title;
    private String description;
    private UUID ownerId;
    private String authorName;
    private String visibility; // SYSTEM | PUBLIC | PRIVATE
    private Integer sortOrder;
    private Boolean isOwner;
    private Integer wordSetCount;
    private Double ratingAvg;
    private Long ratingCount;
    private List<WordSetReponseDTO> wordSets;
}
