package com.bunary.vocab.resource.youtube.dto.response;

import java.util.List;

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
public class YoutubeLessonBatchImportRes {
    private int total;
    private int created;
    private int updated;
    private int failed;
    private List<String> errors;
}
