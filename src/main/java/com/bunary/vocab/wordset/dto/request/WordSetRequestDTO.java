package com.bunary.vocab.wordset.dto.request;


import com.bunary.vocab.word.dto.request.WordRequestDTO;
import java.util.List;

import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.wordset.model.enums.WordSetLevelEnum;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WordSetRequestDTO {

    private String title;

    private String description;

    private String thumbnail;

    private VisibilityEnum visibility;

    private String author;

    private WordSetLevelEnum level;

    private List<TagReqDTO> tags;

    private List<WordRequestDTO> word;

    private List<Long> removedWordIds;
}
