package com.bunary.vocab.word.dto.response;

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
public class WordResourceResDTO {
    private Long id;
    private String word;
    private String ipa;
    private String audio;
    private String partOfSpeech;
    private String definition;
    private String meaning;
    private List<WordResourceImgResDTO> images;
    private List<WordResourceExampleResDTO> examples;
}
