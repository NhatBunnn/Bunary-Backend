package com.bunary.vocab.learning.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.bunary.vocab.learning.model.enums.MemoryStatusEnum;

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
public class UserWordProgressResDTO {
    private Long id;
    private Long wordId;
    private String term;
    private String ipa;
    private String meaning;
    private Integer repetitions;
    private Double easinessFactor;
    private Integer intervalDays;
    private LocalDate nextReviewDate;
    private MemoryStatusEnum status;
    private Instant lastReviewedAt;
}
