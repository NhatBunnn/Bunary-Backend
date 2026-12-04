package com.bunary.vocab.presence.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Tracks active WebSocket sessions per user so online status remains accurate
 * across multiple tabs or devices.
 */
@Service
public class PresenceService {

    private final ConcurrentHashMap<String, Set<String>> userSessions = new ConcurrentHashMap<>();

    /**
     * Registers a WebSocket session for a user.
     *
     * @return true if the user transitioned from offline to online
     */
    public boolean userConnected(String userId, String sessionId) {
        if (userId == null || userId.isBlank() || sessionId == null || sessionId.isBlank()) {
            return false;
        }
        final boolean[] becameOnline = { false };
        userSessions.compute(userId, (key, sessions) -> {
            if (sessions == null || sessions.isEmpty()) {
                becameOnline[0] = true;
                Set<String> newSet = ConcurrentHashMap.newKeySet();
                newSet.add(sessionId);
                return newSet;
            }
            sessions.add(sessionId);
            return sessions;
        });
        return becameOnline[0];
    }

    /**
     * Unregisters a WebSocket session for a user.
     *
     * @return true if the user transitioned from online to offline
     */
    public boolean userDisconnected(String userId, String sessionId) {
        if (userId == null || userId.isBlank() || sessionId == null || sessionId.isBlank()) {
            return false;
        }
        final boolean[] becameOffline = { false };
        userSessions.computeIfPresent(userId, (key, sessions) -> {
            sessions.remove(sessionId);
            if (sessions.isEmpty()) {
                becameOffline[0] = true;
                return null;
            }
            return sessions;
        });
        return becameOffline[0];
    }

    public Set<String> getOnlineUserIds() {
        return Set.copyOf(userSessions.keySet());
    }

    public boolean isOnline(String userId) {
        if (userId == null || userId.isBlank()) {
            return false;
        }
        Set<String> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }
}
