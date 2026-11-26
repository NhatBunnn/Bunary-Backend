package com.bunary.vocab.learning.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
public class SubmitStage3ReqDTO {

    @NotNull(message = "sessionId không được để trống")
    private UUID sessionId;

    @NotNull(message = "Danh sách câu trả lời không được để trống")
    @Valid
    private List<Stage3AnswerItemDTO> answers;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Stage3AnswerItemDTO {
        @NotNull
        private Long questionId;
        private String selectedOptionId;
    }
}

