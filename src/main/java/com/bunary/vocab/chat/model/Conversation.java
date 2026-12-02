package com.bunary.vocab.chat.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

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
@Document(collection = "conversations")
public class Conversation {

    @Id
    private String id;

    private ConversationType type;

    private String name;

    private String avatar;

    private String createdBy;

    @Indexed
    @Builder.Default
    private List<String> participantIds = new ArrayList<>();

    @Indexed(unique = true, sparse = true)
    private String directKey;

    private String lastMessageContent;

    private String lastMessageSenderId;

    private Instant lastMessageAt;

    @Builder.Default
    private Map<String, Integer> unreadCounts = new HashMap<>();

    private Instant createdAt;

    private Instant updatedAt;
}
