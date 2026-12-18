package com.bunary.vocab.typing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingAttemptResponse {
    private Long lessonId;
    private String mode;
    private Integer accuracy;
    private Integer durationSec;
    private Boolean passed;
    private Boolean lessonCompleted;
    private Integer bestTestAccuracy;
}
