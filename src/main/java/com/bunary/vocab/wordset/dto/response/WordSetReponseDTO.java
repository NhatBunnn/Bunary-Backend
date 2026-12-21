package com.bunary.vocab.wordset.dto.response;


import com.bunary.vocab.collection.dto.response.CollectionResDTO;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.word.dto.response.WordReponseDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.bunary.vocab.word.dto.request.WordRequestDTO;

import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.wordset.model.enums.WordSetLevelEnum;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class WordSetReponseDTO {
    private Long id;

    private String title;

    private String description;

    private String thumbnail;

    private VisibilityEnum visibility;

    private Boolean isSystem;

    private ModerationStatusEnum moderationStatus;

    private String moderationReason;

    private WordSetLevelEnum level;

    private UUID authorId;

    private UserResponseDTO author;

    private List<TagResDTO> tags = new ArrayList<>();

    private List<WordRequestDTO> word = new ArrayList<>();

    private List<WordReponseDTO> words = new ArrayList<>();

    private List<CollectionResDTO> collections = new ArrayList<>();

    public WordSetStatResDTO stat;

}
