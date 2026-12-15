package com.bunary.vocab.word.dto.response;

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
public class WordResourceMorphemeResDTO {
    private Long id;
    private String tokenText;
    private String role;
    private Integer position;
    private Long morphemeId;
    private String morphemeType;
    private String variant;
    private String note;
    private Long linkedWordId;
    private String linkedWord;
    private String linkedWordMeaning;
}
