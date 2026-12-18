package com.bunary.vocab.typing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingAiGenerateRequest {
    private String topicTitle;
    private String topicVi;
    private String lessonTitle;
    private String cefr; // A1..C2
    private Integer count;
    private String extraPrompt;
}
