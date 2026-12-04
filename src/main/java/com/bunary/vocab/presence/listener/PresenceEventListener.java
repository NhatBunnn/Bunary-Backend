package com.bunary.vocab.presence.listener;

import java.security.Principal;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.bunary.vocab.presence.dto.PresenceEventDTO;
import com.bunary.vocab.presence.service.PresenceService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PresenceEventListener {

    private static final String PRESENCE_TOPIC = "/topic/presence";

    private final PresenceService presenceService;
    private final SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        String sessionId = accessor.getSessionId();

        if (user == null || user.getName() == null || user.getName().isBlank()) {
            return;
        }

        String userId = user.getName();
        if (presenceService.userConnected(userId, sessionId)) {
            messagingTemplate.convertAndSend(PRESENCE_TOPIC, new PresenceEventDTO(userId, true));
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        String sessionId = accessor.getSessionId();

        if (user == null || user.getName() == null || user.getName().isBlank()) {
            return;
        }

        String userId = user.getName();
        if (presenceService.userDisconnected(userId, sessionId)) {
            messagingTemplate.convertAndSend(PRESENCE_TOPIC, new PresenceEventDTO(userId, false));
        }
    }
}
