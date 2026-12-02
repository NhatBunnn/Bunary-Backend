package com.bunary.vocab.chat.dto.response;

import java.time.Instant;
import java.util.List;

import com.bunary.vocab.chat.model.enums.ConversationType;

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
public class ConversationResDTO {
    private String id;
    private ConversationType type;
    private String name;
    private String avatar;
    private String createdBy;
    private List<ChatParticipantDTO> participants;
    private String lastMessageContent;
    private String lastMessageSenderId;
    private Instant lastMessageAt;
    private int unreadCount;
    private Instant createdAt;
}
