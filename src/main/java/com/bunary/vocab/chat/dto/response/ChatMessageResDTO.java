package com.bunary.vocab.chat.dto.response;

import java.time.Instant;

import com.bunary.vocab.chat.model.enums.MessageType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageResDTO {
    private String id;
    private String conversationId;
    private String messageContent;
    private String receiverId;
    private String senderId;
    private String senderName;
    private String senderAvatar;
    private MessageType type;
    private Instant timestamp;
}
