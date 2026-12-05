package com.bunary.vocab.ytlesson.dto.request;

import java.util.List;

import com.bunary.vocab.ytlesson.model.document.YtLessonTranscript.TranscriptSentence;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class YtLessonImportReq {

    @NotBlank(message = "youtubeId không được để trống")
    private String youtubeId;

    @NotBlank(message = "title không được để trống")
    private String title;

    private String channelName;

    private String thumbnailUrl;

    @NotNull(message = "durationSeconds không được để trống")
    private Integer durationSeconds;

    private String level;

    private String topic;

    @Builder.Default
    private Boolean isPublished = true;

    @NotEmpty(message = "sentences không được để trống")
    private List<TranscriptSentence> sentences;
}
