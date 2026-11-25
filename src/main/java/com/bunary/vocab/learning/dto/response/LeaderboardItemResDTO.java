package com.bunary.vocab.learning.dto.response;

import java.util.UUID;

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
public class LeaderboardItemResDTO {
    private int rank;
    private UUID userId;
    private String username;
    private String fullName;
    private String avatar;
    private int highestScore;
    private int durationSeconds;
    private String formattedDuration;
}
