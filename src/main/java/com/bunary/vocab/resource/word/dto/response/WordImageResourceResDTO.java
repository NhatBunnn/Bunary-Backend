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
public class WordImageResourceResDTO {
    private Long id;
    private String url;
    private Boolean isPrimary;
}
