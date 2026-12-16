package com.bunary.vocab.resource.word.dto.response;

import java.util.List;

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
public class WordMorphemeDetailResDTO {
    private String token;
    private String type;
    private List<String> variants;
    private List<MorphemeWordItemDTO> words;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MorphemeWordItemDTO {
        private Long id;
        private String word;
        private String meaning;
        private String cefrLevel;
        private String partOfSpeech;
        private String formula;
    }
}
