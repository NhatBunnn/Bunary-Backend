package com.bunary.vocab.grammar.dto;

import lombok.Data;

@Data
public class GrammarAiTheoryRequest {
    private String topicEn;
    private String topicVi;
    private String level;
    private String formula;
    private String extraPrompt;
}
