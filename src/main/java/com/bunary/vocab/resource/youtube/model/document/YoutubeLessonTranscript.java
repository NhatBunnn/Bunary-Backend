package com.bunary.vocab.resource.youtube.model.document;

import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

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
@Document(collection = "yt_lesson_transcripts")
public class YoutubeLessonTranscript {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long lessonId;

    private String youtubeId;

    private List<TranscriptSentence> sentences;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TranscriptSentence {
        private Integer idx;
        private Double start;
        private Double end;
        private String text;
        private String translation;
        private List<TranscriptWord> words;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TranscriptWord {
        private String w;
        private Double s;
        private Double e;
        private String ipa;
    }
}
