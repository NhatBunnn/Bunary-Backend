package com.bunary.vocab.wordset.dto.event;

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
public class WordSetModerationQueuePayload {
    private Long wordSetId;
    private Long moderationVersion;
}
