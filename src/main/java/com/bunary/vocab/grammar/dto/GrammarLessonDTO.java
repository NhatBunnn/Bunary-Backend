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
public class GrammarLessonDTO {
    private Long dbId;
    private String id;
    private String order;
    private String group;
    private String groupLabel;
    private String en;
    private String vi;
    private String formula;
    private String intro;
    private String contentHtml;
    private List<Map<String, Object>> xraySentences;
    private List<Map<String, Object>> posLegend;
    private List<Map<String, Object>> canonicalExercises;
    private List<String> enabledModes;
    private List<GrammarSectionDTO> sections;
}
