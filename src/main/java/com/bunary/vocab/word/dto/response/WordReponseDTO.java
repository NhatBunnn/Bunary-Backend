package com.bunary.vocab.word.dto.response;


import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class WordReponseDTO {
    private Long id;

    private String thumbnail;

    private String term;

    private String ipa;

    private String partOfSpeech;

    private String meaning;

    private String example;

    private String exampleMeaning;

    private WordSetReponseDTO wordSet;

}
