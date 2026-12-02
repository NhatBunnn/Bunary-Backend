package com.bunary.vocab.user.dto.response;

import java.time.Instant;

import com.bunary.vocab.user.model.enums.FriendshipStatusEnum;
import com.fasterxml.jackson.annotation.JsonInclude;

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
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class FriendshipResDTO {
    private Long id;
    private UserResponseDTO requester;
    private UserResponseDTO addressee;
    private Instant createdAt;

    private FriendshipStatusEnum friendshipStatus;

}
