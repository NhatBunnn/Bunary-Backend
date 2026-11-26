package com.bunary.vocab.ai.dto.response;

import com.bunary.vocab.ai.model.AiTicketStatus;
import com.bunary.vocab.ai.model.AiTicketType;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO trả về cho Frontend khi tạo vé hoặc poll trạng thái AiQueueTicket.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AiQueueTicketResponse {
    private String ticketId;
    private AiTicketType type;
    private AiTicketStatus status;
    private Long position;
    private Object result;
    private String error;
}
