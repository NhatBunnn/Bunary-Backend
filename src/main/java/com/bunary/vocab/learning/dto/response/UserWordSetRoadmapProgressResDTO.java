package com.bunary.vocab.learning.dto.response;

import java.time.Instant;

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
public class UserWordSetRoadmapProgressResDTO {
    private Long id;
    private Long wordSetId;
    private Integer currentStep;
    private Boolean stage1Completed;
    private Integer stage2HighestScore;
    private Integer stage3HighestScore;
    private Integer stage3DurationSeconds;
    private Boolean isMastered;
    private Boolean unlockedStory;
    private Instant lastStudiedAt;
}
