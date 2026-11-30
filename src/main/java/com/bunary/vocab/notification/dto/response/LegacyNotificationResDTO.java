package com.bunary.vocab.notification.dto.response;

import java.time.Instant;

import com.bunary.vocab.user.dto.response.UserResponseDTO;

import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class LegacyNotificationResDTO {
    private Long id;
    private String type; // "rate", "like", "comment"...
    private String message;
    private String targetType; // "wordset", "post", "comment"
    private String targetId;
    private Instant timestamp;
    private UserResponseDTO fromUser;
}
