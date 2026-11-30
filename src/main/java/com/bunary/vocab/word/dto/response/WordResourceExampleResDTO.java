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
public class WordResourceExampleResDTO {
    private Long id;
    private String sentence;
    private String translation;
}
