package com.bunary.vocab.learning.dto.response;

import java.time.Instant;
import java.util.List;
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
public class StartLearningSessionResDTO {

    private UUID sessionId;
    private Long wordSetId;
    private Integer stage;
    private Instant startedAt;
    private List<Stage3QuestionDTO> questions;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Stage3QuestionDTO {
        private Long id;
        private String promptLabel;
        private String term;
        private String ipa;
        private boolean allowAudio;
        private String question;
        private List<OptionDTO> options;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OptionDTO {
        private String id;
        private String text;
    }
}
