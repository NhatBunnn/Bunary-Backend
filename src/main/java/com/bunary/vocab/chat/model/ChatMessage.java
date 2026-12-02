package com.bunary.vocab.chat.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.bunary.vocab.chat.model.enums.MessageType;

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
@Document(collection = "chat_messages")
@CompoundIndex(name = "conv_timestamp_idx", def = "{'conversationId': 1, 'timestamp': -1}")
public class ChatMessage {

    @Id
    private String id;

    @Indexed
    private String conversationId;

    private String messageContent;

    private Instant timestamp;

    private String senderId;

    private String receiverId;

    @Builder.Default
    private MessageType type = MessageType.TEXT;
}
