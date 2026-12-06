package com.velas.transitAds.service;

import com.velas.transitAds.dto.response.WsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class WebSocketMessageService {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public WebSocketMessageService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Send a private event to a specific authenticated user.
     * Delivered to: /user/{username}/queue/{destination}
     */
    public <T> void sendToUser(String username, String destination, WsResponse<T> payload) {
        log.debug("Sending private WebSocket event [{}] to user [{}] at destination [{}]",
                payload.event(), username, destination);
        messagingTemplate.convertAndSendToUser(username, destination, payload);
    }

    /**
     * Broadcast an event to all subscribers of a public topic.
     * Delivered to: /topic/{destination}
     */
    public <T> void broadcast(String destination, WsResponse<T> payload) {
        log.debug("Broadcasting WebSocket event [{}] to destination [{}]", payload.event(), destination);
        messagingTemplate.convertAndSend(destination, payload);
    }
}