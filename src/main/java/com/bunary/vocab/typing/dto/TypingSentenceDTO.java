package com.bunary.vocab.typing.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingSentenceDTO {
    private Long id;
    private Integer order;
    private String en;
    private String vi;
    private String context;
    private String chunk;
    private String note;
    private String audioUrl;
    private Integer partNumber;
    private String partTitle;
    private String grammarStt;
    private String grammarTitle;
    private List<String> alternatives;
}
