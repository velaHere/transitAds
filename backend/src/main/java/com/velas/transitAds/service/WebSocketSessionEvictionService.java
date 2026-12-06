package com.velas.transitAds.service;

import com.velas.transitAds.dto.response.WsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class WebSocketSessionEvictionService {

    private static final String SESSION_QUEUE = "/queue/session";
    private static final int FORCE_CLOSE_CODE = 4001;

    private final WebSocketSessionRegistry sessionRegistry;
    private final WebSocketMessageService messageService;

    @Autowired
    public WebSocketSessionEvictionService(
            WebSocketSessionRegistry sessionRegistry,
            WebSocketMessageService messageService
    ) {
        this.sessionRegistry = sessionRegistry;
        this.messageService = messageService;
    }

    public void evictUserSessions(String username, String reason, String message) {
        Set<String> activeSessions = sessionRegistry.getSessionIdsForUser(username);
        if(activeSessions.isEmpty()) return;

        log.info("Evicting {} active WebSocket session(s) for user [{}] due to [{}]",
                activeSessions.size(), username, reason);

        messageService.sendToUser(
                username,
                SESSION_QUEUE,
                WsResponse.success(
                        "SESSION_TERMINATED",
                        message,
                        Map.of("reason", reason)
                )
        );

        CloseStatus closeStatus = new CloseStatus(FORCE_CLOSE_CODE, reason);
        CompletableFuture.runAsync(
                () -> sessionRegistry.closeTransportSessions(activeSessions, closeStatus),
                CompletableFuture.delayedExecutor(250, TimeUnit.MILLISECONDS)
        );
    }


}
