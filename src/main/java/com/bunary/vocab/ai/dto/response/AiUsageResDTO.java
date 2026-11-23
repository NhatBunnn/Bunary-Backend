package com.bunary.vocab.ai.dto.response;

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
public class AiUsageResDTO {
    private int dailyLimit;
    private int dailyUsed;
    private int freeRemaining;
    private int bonusCredits;
    private int totalAvailable;
    private int crystalBalance;
}
