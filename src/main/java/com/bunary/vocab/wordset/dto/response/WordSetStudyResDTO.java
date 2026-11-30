package com.bunary.vocab.wordset.dto.response;


import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.word.dto.response.WordReponseDTO;
import java.time.Instant;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WordSetStudyResDTO {
    private Long id;

    private int studyCount;

    private Instant createdAt;

    private Instant updatedAt;

    private WordReponseDTO wordReponseDTO;

    private UserResponseDTO userResponseDTO;
}
