package com.bunary.vocab.ai.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.ai.dto.response.AiQueueTicketResponse;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/ai/queue")
@RequiredArgsConstructor
public class AiQueueController {

    private final IAiQueueService aiQueueService;
    private final SecurityUtil securityUtil;

    @GetMapping("/{ticketId}")
    public ResponseEntity<SuccessReponseDTO> getTicketStatus(@PathVariable String ticketId) {
        UUID userId = securityUtil.getCurrentUserId();
        AiQueueTicketResponse ticket = aiQueueService.getTicket(ticketId, userId);
        return ResponseEntity.ok(
                SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Lấy trạng thái hàng đợi AI thành công")
                        .data(ticket)
                        .build());
    }
}
