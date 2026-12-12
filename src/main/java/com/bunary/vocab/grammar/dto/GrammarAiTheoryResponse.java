package com.bunary.vocab.grammar.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrammarAiTheoryResponse {
    private String intro;
    private String formula;
    private List<GrammarSectionDTO> sections;
}
