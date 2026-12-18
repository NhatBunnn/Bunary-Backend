package com.bunary.vocab.typing.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingAiGenerateResponse {
    private List<TypingSentenceDTO> sentences;
}
