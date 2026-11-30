package com.bunary.vocab.wordset.dto.response;


import com.bunary.vocab.user.dto.response.UserResponseDTO;
import java.time.Instant;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WordSetRatingResDTO {
    private Long id;

    private int value;

    private String comment;

    private UserResponseDTO user;

    private Instant createdAt;

    private Instant updatedAt;
}
