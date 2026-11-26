package com.bunary.vocab.learning.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class StartLearningSessionReqDTO {

    @NotNull(message = "wordSetId không được để trống")
    private Long wordSetId;

    @NotNull(message = "stage không được để trống")
    @Min(value = 1, message = "stage phải từ 1 đến 3")
    @Max(value = 3, message = "stage phải từ 1 đến 3")
    private Integer stage;
}
