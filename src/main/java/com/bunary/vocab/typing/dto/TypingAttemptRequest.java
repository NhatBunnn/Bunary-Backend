package com.bunary.vocab.typing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingAttemptRequest {
    private Long lessonId;
    private String mode; // SHADOW | CLOZE | DICTATION | RECALL | TEST
    private Integer accuracy;
    private Integer durationSec;
    private Integer completedSentences;
    private Integer totalSentences;
}
