package com.bunary.vocab.resource.word.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordSenseResourceResDTO {
    private Long id;
    private String partOfSpeech;
    private Integer sortOrder;
    private String definitionEn;
    private String definitionVi;
    private String exampleEn;
    private String exampleVi;
    private String synonymsJson;
    private String antonymsJson;
}
