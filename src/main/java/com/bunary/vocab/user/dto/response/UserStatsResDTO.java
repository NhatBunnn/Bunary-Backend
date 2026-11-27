package com.bunary.vocab.user.dto.response;

import java.time.LocalDate;

import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserStatsResDTO {
    private Long id;

    // Learning stats
    private int learnedWordSetsCount;
    private long learnedWordsCount;
    private long learningWordsCount;
    private long unlearnedWordsCount;
    private long dueReviewCount;
    private long todayReviewedWordsCount;
    private int wordsetCreatedCount;

    // Points & rewards
    private int point;
    private int spark;

    // Streak
    private int streak;
    private int max_streak;

    // Date
    private LocalDate createdAt;
}
