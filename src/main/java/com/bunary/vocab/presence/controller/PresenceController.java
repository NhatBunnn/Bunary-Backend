package com.bunary.vocab.presence.controller;

import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.presence.service.PresenceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/presence")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    @GetMapping("/online")
    public ResponseEntity<?> getOnlineUsers() {
        Set<String> onlineUserIds = presenceService.getOnlineUserIds();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Fetched online users successfully")
                .data(onlineUserIds)
                .build());
    }

    @GetMapping("/online/{userId}")
    public ResponseEntity<?> isUserOnline(@PathVariable String userId) {
        boolean online = presenceService.isOnline(userId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Fetched user online status successfully")
                .data(online)
                .build());
    }
}
