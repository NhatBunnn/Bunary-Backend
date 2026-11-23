package com.bunary.vocab.ai.dto.response;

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
public class AutoFillWordDTO {
    private String term;
    private String ipa;
    private String partOfSpeech;
    private String meaning;
    private String example;
    private String exampleMeaning;
    private String thumbnail;
    private boolean found;
}
