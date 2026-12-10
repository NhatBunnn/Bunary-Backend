package com.bunary.vocab.grammar.dto;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrammarSectionDTO {
    private String key;
    private String badge;
    private String title;
    private String summary;
    private String quizLabel;
    private List<Map<String, Object>> items;
}
