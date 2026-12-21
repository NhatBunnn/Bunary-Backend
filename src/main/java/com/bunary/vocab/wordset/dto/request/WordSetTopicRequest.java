package com.bunary.vocab.wordset.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WordSetTopicRequest {
    private String title;
    private String description;
    private String visibility; // PUBLIC | PRIVATE
}
