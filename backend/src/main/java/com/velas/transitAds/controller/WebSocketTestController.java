package com.velas.transitAds.controller;

import com.velas.transitAds.dto.response.WsResponse;
import com.velas.transitAds.entity.AuthenticatedUser;
import com.velas.transitAds.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

@Slf4j
@Controller
public class WebSocketTestController {

    @MessageMapping("/ping")
    @SendToUser("/queue/pong")
    public WsResponse<Map<String, Object>> handlePing(
            @Payload String message,
            Principal principal
    ) {
        Authentication authentication = (Authentication) principal;
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();

        log.info("Received WebSocket ping from user {}: {}", user.getUsername(), message);

        Map<String, Object> data = Map.of(
                "receivedMessage", message,
                "userEmail", user.getUsername(),
                "roles", user.roles()
        );

        return WsResponse.success("PONG", "Pong response received", data);
    }

    @MessageMapping("/error-test")
    public void handleErrorTest(Principal principal) {
        // Intentionally throw an ApiException to verify the WebSocketExceptionHandler
        throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_TEST_PAYLOAD",
                "This is a simulated WebSocket business error.",
                Map.of()
        );
    }
}