package com.bunary.vocab.ai.model;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Vé chờ xử lý AI lưu trên Redis (TTL tự động dọn dẹp).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiQueueTicket {
    private String ticketId;
    private UUID userId;
    private AiTicketType type;
    private String payload;
    private AiTicketStatus status;
    private Long position;
    private String result;
    private String error;
    private Instant createdAt;
    private Instant updatedAt;
}
