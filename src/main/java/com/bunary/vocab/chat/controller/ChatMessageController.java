package com.bunary.vocab.chat.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.chat.dto.request.AddGroupMembersRequestDTO;
import com.bunary.vocab.chat.dto.request.CreateGroupRequestDTO;
import com.bunary.vocab.chat.dto.request.SendMessageRequestDTO;
import com.bunary.vocab.chat.dto.response.ChatMessageResDTO;
import com.bunary.vocab.chat.dto.response.ConversationResDTO;
import com.bunary.vocab.chat.service.IChatMessageService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.common.dto.response.PageResponseDTO;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1")
public class ChatMessageController {

        private final IChatMessageService chatMessageService;

        @MessageMapping("/chat.send")
        public void sendMessage(
                        @Payload SendMessageRequestDTO message,
                        Principal principal) {
                if (principal == null) {
                        return;
                }
                this.chatMessageService.sendMessage(message, principal.getName());
        }

        @GetMapping("/chat/conversations")
        public ResponseEntity<?> getMyConversations() {
                List<ConversationResDTO> result = this.chatMessageService.getMyConversations();
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Fetched conversations successfully")
                                .data(result)
                                .build());
        }

        @PostMapping("/chat/conversations/direct/{targetUserId}")
        public ResponseEntity<?> getOrCreateDirectConversation(@PathVariable String targetUserId) {
                ConversationResDTO result = this.chatMessageService.getOrCreateDirectConversation(targetUserId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Fetched direct conversation successfully")
                                .data(result)
                                .build());
        }

        @PostMapping("/chat/conversations/group")
        public ResponseEntity<?> createGroupConversation(@Valid @RequestBody CreateGroupRequestDTO request) {
                ConversationResDTO result = this.chatMessageService.createGroupConversation(request);
                return ResponseEntity.status(201).body(SuccessReponseDTO.builder()
                                .statusCode(201)
                                .message("Group conversation created successfully")
                                .data(result)
                                .build());
        }

        @PostMapping("/chat/conversations/{conversationId}/members")
        public ResponseEntity<?> addMembersToGroup(
                        @PathVariable String conversationId,
                        @Valid @RequestBody AddGroupMembersRequestDTO request) {
                ConversationResDTO result = this.chatMessageService.addMembersToGroup(conversationId, request);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Members added successfully")
                                .data(result)
                                .build());
        }

        @PostMapping("/chat/conversations/{conversationId}/leave")
        public ResponseEntity<?> leaveGroup(@PathVariable String conversationId) {
                this.chatMessageService.leaveGroup(conversationId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Left group successfully")
                                .build());
        }

        @PostMapping("/chat/conversations/{conversationId}/read")
        public ResponseEntity<?> markAsRead(@PathVariable String conversationId) {
                this.chatMessageService.markAsRead(conversationId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Marked as read")
                                .build());
        }

        @GetMapping("/chat/conversations/{conversationId}/messages")
        public ResponseEntity<?> getMessages(
                        @PathVariable String conversationId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                Page<ChatMessageResDTO> result = this.chatMessageService.getMessages(
                                conversationId,
                                PageRequest.of(page, size, Sort.by("timestamp").descending()));

                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Fetched messages successfully")
                                .data(result.getContent())
                                .pagination(new PageResponseDTO(result))
                                .build());
        }
}
