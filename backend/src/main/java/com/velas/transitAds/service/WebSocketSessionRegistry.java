package com.velas.transitAds.service;

import com.velas.transitAds.core.domain.AccountType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class WebSocketSessionRegistry {

    public record ActiveWsSession(
            String sessionId,
            String userId,
            String username,
            AccountType accountType,
            Instant connectedAt
    ) {
    }

    private final ConcurrentHashMap<String, ActiveWsSession> sessionsById = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> sessionIdsByUsername = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, WebSocketSession> transportSessionsById = new ConcurrentHashMap<>();

    public void registerTransport(WebSocketSession session) {
        if (session != null) {
            transportSessionsById.put(session.getId(), session);
        }
    }

    public void unregisterTransport(WebSocketSession session) {
        if (session != null) {
            transportSessionsById.remove(session.getId());
        }
    }

    public void register(String sessionId, String userId, String username, AccountType accountType) {
        ActiveWsSession session = new ActiveWsSession(
                sessionId,
                userId,
                username,
                accountType,
                Instant.now()
        );

        sessionsById.put(sessionId, session);
        sessionIdsByUsername.compute(username, (key, existing) -> {
            Set<String> set = (existing != null) ? existing : ConcurrentHashMap.newKeySet();
            set.add(sessionId);
            return set;
        });
    }

    public Optional<ActiveWsSession> unregister(String sessionId) {
        if (sessionId == null) {
            return Optional.empty();
        }

        ActiveWsSession removed = sessionsById.remove(sessionId);
        if (removed == null) {
            return Optional.empty();
        }

        sessionIdsByUsername.computeIfPresent(removed.username(), (key, existing) -> {
            existing.remove(sessionId);
            return existing.isEmpty() ? null : existing;
        });

        return Optional.of(removed);
    }

    public void closeTransportSessions(Collection<String> sessionIds, CloseStatus status) {
        for (String sessionId : sessionIds) {
            WebSocketSession session = transportSessionsById.remove(sessionId);
            if (session != null && session.isOpen()) {
                try {
                    session.close(status);
                } catch (IOException ex) {
                    log.warn("Failed to close WebSocket transport session [{}]: {}", sessionId, ex.getMessage());
                }
            }
        }
    }

    public boolean isUserConnected(String username) {
        Set<String> ids = sessionIdsByUsername.get(username);
        return ids != null && !ids.isEmpty();
    }

    public Set<String> getSessionIdsForUser(String username) {
        Set<String> ids = sessionIdsByUsername.get(username);
        return ids != null ? Set.copyOf(ids) : Collections.emptySet();
    }

    public Optional<ActiveWsSession> getSession(String sessionId) {
        return Optional.ofNullable(sessionsById.get(sessionId));
    }

    public int getActiveSessionCount() {
        return sessionsById.size();
    }
}