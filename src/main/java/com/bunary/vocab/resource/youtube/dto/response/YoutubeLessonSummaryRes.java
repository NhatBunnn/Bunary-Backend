package com.bunary.vocab.resource.youtube.dto.response;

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
public class YoutubeLessonSummaryRes {
    private Long id;
    private String youtubeId;
    private String title;
    private String channelName;
    private String thumbnailUrl;
    private Integer durationSeconds;
    private Integer sentenceCount;
    private String level;
    private String topic;
}
