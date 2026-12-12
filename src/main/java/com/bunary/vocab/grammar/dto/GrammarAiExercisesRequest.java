package com.bunary.vocab.grammar.dto;

import lombok.Data;

@Data
public class GrammarAiExercisesRequest {
    private String topicEn;
    private String topicVi;
    private String level;
    private String formula;
    private Integer count;
    private String extraPrompt;
}
