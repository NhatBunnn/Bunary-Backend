package com.bunary.vocab.word.dto.request;

import com.bunary.vocab.wordset.model.WordSet;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
public class WordRequestDTO {
    private Long id;

    private String thumbnail;

    private String term;

    private String ipa;

    private String partOfSpeech;

    private String meaning;

    private String example;

    private String exampleMeaning;

    private WordSet wordSet;

}
