package com.bunary.vocab.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.bunary.vocab.notification.model.Notification;
import com.bunary.vocab.notification.model.enums.NotificationType;
import com.bunary.vocab.notification.model.enums.TargetType;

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
public class NotificationResDTO {
    private String id;
    private UUID receiverId;
    private Notification.Actor actor;
    private NotificationType type;
    private TargetType targetType;
    private String targetId;
    private String title;
    private String message;
    private boolean isRead;
    private Instant createdAt;
}
