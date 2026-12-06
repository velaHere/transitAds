package com.velas.transitAds.exception;

import com.velas.transitAds.dto.response.WsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;

import java.security.Principal;

@Slf4j
@ControllerAdvice
public class WebSocketExceptionHandler {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public WebSocketExceptionHandler(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageExceptionHandler(ApiException.class)
    @SendToUser("/queue/errors")
    public WsResponse<?> handleApiException(ApiException ex, Principal principal) {
        String username = principal != null ? principal.getName() : "Anonymous";
        log.warn("WebSocket ApiException for user [{}]: {}", username, ex.getMessage());

        return WsResponse.failure(ex.getCode(), ex.getMessage());
    }

    @MessageExceptionHandler(AccessDeniedException.class)
    @SendToUser("/queue/errors")
    public WsResponse<?> handleAccessDenied(AccessDeniedException ex, Principal principal) {
        String username = principal != null ? principal.getName() : "Anonymous";
        log.warn("WebSocket AccessDenied for user [{}]: {}", username, ex.getMessage());

        return WsResponse.failure("FORBIDDEN", "You do not have permission to perform this action.");
    }

    @MessageExceptionHandler(Exception.class)
    @SendToUser("/queue/errors")
    public WsResponse<?> handleGeneralException(Exception ex, Principal principal) {
        String username = principal != null ? principal.getName() : "Anonymous";
        log.error("Unhandled WebSocket exception for user [{}]: ", username, ex);

        return WsResponse.failure("INTERNAL_ERROR", "An unexpected error occurred.");
    }
}
