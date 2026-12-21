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
public class GrammarCollectionDTO {
    private Long dbId;
    private String stt;
    private String stageId;
    private String en;
    private String vi;
    private String scope;
    private Boolean published;
    private Integer sortOrder;
    private List<Map<String, Object>> groups;
    private List<GrammarLessonDTO> lessons;
}
