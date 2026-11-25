package com.bunary.vocab.ai.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestWordsResDTO {
    private List<AutoFillWordDTO> words;
    private String description;
    private String suggestedThumbnail;
    private AiUsageResDTO usage;
}
