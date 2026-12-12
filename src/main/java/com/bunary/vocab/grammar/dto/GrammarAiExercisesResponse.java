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
public class GrammarAiExercisesResponse {
    private List<Map<String, Object>> canonicalExercises;
}
