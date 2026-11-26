package com.bunary.vocab.learning.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitStage3ResDTO {

    private int score;
    private int correctCount;
    private int totalQuestions;
    private int durationSeconds;
    private boolean passed;
    private UserWordSetRoadmapProgressResDTO roadmap;
    private List<QuestionResultDTO> results;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QuestionResultDTO {
        private Long questionId;
        private String selectedOptionId;
        private String correctOptionId;
        @JsonProperty("isCorrect")
        private boolean isCorrect;
    }
}

