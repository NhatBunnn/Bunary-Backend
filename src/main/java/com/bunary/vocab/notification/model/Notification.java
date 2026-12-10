package com.bunary.vocab.notification.model;

import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.bunary.vocab.notification.model.enums.NotificationType;
import com.bunary.vocab.notification.model.enums.TargetType;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "notifications")
public class Notification {

    @Id
    private String id;

    private UUID receiverId;

    private Actor actor;

    private NotificationType type; // enum: RATE, COMMENT, FOLLOW, SYSTEM

    private TargetType targetType; // enum: WORDSET, POST, LESSON, USER
    private String targetId; // ID của object liên quan

    private String title;
    private String message;

    private boolean isRead = false;

    private Instant createdAt;

    // Nested actor info
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Actor {
        private UUID id;
        private String fullName;
        private String avatar;
    }
}
