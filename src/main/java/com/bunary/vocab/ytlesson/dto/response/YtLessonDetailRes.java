package com.bunary.vocab.ytlesson.dto.response;

import java.util.List;

import com.bunary.vocab.ytlesson.model.document.YtLessonTranscript.TranscriptSentence;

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
public class YtLessonDetailRes {
    private Long id;
    private String youtubeId;
    private String title;
    private String channelName;
    private String thumbnailUrl;
    private Integer durationSeconds;
    private Integer sentenceCount;
    private String level;
    private String topic;
    private List<TranscriptSentence> sentences;
}
