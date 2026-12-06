package com.velas.transitAds.security;

import com.velas.transitAds.entity.AuthenticatedUser;
import com.velas.transitAds.service.WebSocketSessionEvictionService;
import com.velas.transitAds.service.WebSocketSessionRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

@Slf4j
@Component
public class WebSocketLifecycleListener {

    private final WebSocketSessionRegistry sessionRegistry;
    private final WebSocketSessionEvictionService evictionService;

    @Autowired
    public WebSocketLifecycleListener(WebSocketSessionRegistry sessionRegistry, WebSocketSessionEvictionService evictionService) {
        this.sessionRegistry = sessionRegistry;
        this.evictionService = evictionService;
    }

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Principal principal = event.getUser();

        if(sessionId == null || !(principal instanceof Authentication auth) || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            log.warn("Received SessionConnectedEvent without valid session/user: sessionId={}", sessionId);
            return;
        }

        if(sessionRegistry.isUserConnected(user.getUsername())) {
            evictionService.evictUserSessions(
                    user.getUsername(),
                    "NEW_SESSION",
                    "You have been logged out because a new session was started on another device."
            );
        }

        sessionRegistry.register(
                sessionId,
                user.id(),
                user.getUsername(),
                user.accountType()
        );

        log.info(
                "WebSocket connected: user={}, accountType={}, sessionId={}, userSessions={}, totalActive={}",
                user.getUsername(),
                user.accountType(),
                sessionId,
                sessionRegistry.getSessionIdsForUser(user.getUsername()).size(),
                sessionRegistry.getActiveSessionCount()
        );
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        sessionRegistry.unregister(sessionId).ifPresentOrElse(
                removed -> log.info(
                        "WebSocket disconnected: user={}, sessionId={}, closeStatus={}, totalActive={}",
                        removed.username(),
                        sessionId,
                        event.getCloseStatus(),
                        sessionRegistry.getActiveSessionCount()
                ),
                () -> log.debug(
                        "Disconnect for unregistered/rejected WebSocket session: sessionId={}, closeStatus={}",
                        sessionId,
                        event.getCloseStatus()
                )
        );
    }
}
