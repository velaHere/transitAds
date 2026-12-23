package com.velas.transitAds.security;

import com.velas.transitAds.entity.AuthenticatedUser;
import com.velas.transitAds.service.AccessTokenService;
import com.velas.transitAds.service.RateLimitService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    public static final String SESSION_USER_ID_KEY = "userId";

    private final AccessTokenService accessTokenService;
    private final UserDetailsService userDetailsService;
    private final RateLimitService rateLimitService;

    @Autowired
    public WebSocketAuthInterceptor(
            AccessTokenService accessTokenService,
            UserDetailsService userDetailsService,
            RateLimitService rateLimitService
    ) {
        this.accessTokenService = accessTokenService;
        this.userDetailsService = userDetailsService;
        this.rateLimitService = rateLimitService;
    }

    @Override
    public Message<?> preSend(@NotNull Message<?> message, @NotNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }
        String ip = extractIpFromAccessor(accessor);
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();


        switch (accessor.getCommand()) {

            case CONNECT -> {
                // Rate limit WebSocket connection handshake per IP
                if (!rateLimitService.isAllowed("ip:ws:connect:" + ip, RateLimitService.LimitType.WEBSOCKET_CONNECT)) {
                    log.warn("WebSocket connect rate limit exceeded for IP: {}", ip);
                    throw new BadCredentialsException("WebSocket connection rate limit exceeded");
                }
                // Store IP in session for later message-level rate limiting
                if (sessionAttributes != null) {
                    sessionAttributes.put("ws_client_ip", ip);
                }
                // Existing auth logic (unchanged)
                String authHeader = extractAuthorizationHeader(accessor);
                if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                    log.warn("STOMP connect attempt with missing or malformed Authorization header");
                    throw new BadCredentialsException("Missing or invalid Authorization header in STOMP connect");
                }
                String token = authHeader.substring(7).trim();
                if (!StringUtils.hasText(token)) {
                    throw new BadCredentialsException("Empty Bearer token in STOMP connect");
                }
                if (accessTokenService.isTokenExpiredOrInvalid(token)) {
                    log.warn("STOMP connect attempt with invalid or expired token");
                    throw new BadCredentialsException("Expired or invalid token");
                }
                String username = accessTokenService.verifyAndExtractUsername(token);
                if (!StringUtils.hasText(username)) {
                    throw new BadCredentialsException("Could not extract identity from token");
                }
                AuthenticatedUser userDetails =
                        (AuthenticatedUser) userDetailsService.loadUserByUsername(username);
                if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
                    log.warn("STOMP connect attempt by disabled or locked user: {}", username);
                    throw new BadCredentialsException("Account is not active");
                }
                if (!userDetails.verified()) {
                    log.warn("STOMP connect attempt by unverified user: {}", username);
                    throw new BadCredentialsException("Account not verified");
                }
                var authentication = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );
                accessor.setUser(authentication);
                if (sessionAttributes != null) {
                    sessionAttributes.put(SESSION_USER_ID_KEY, userDetails.id());
                }
                log.info("STOMP connection authenticated successfully for user: {}", username);
            }

            case MESSAGE -> {

                // Rate limit outgoing messages per user
                String username = getUsernameFromSession(sessionAttributes);
                if (username != null) {
                    String destination = accessor.getDestination();
                    if (destination != null) {
                        if (destination.equals("/app/notify/broadcast")) {
                            if (!rateLimitService.isAllowed("ws:broadcast:" + username, RateLimitService.LimitType.WEBSOCKET_BROADCAST)) {
                                log.warn("WebSocket broadcast rate limit exceeded for user: {}", username);
                                throw new BadCredentialsException("WebSocket broadcast rate limit exceeded");
                            }
                        } else if (destination.startsWith("/app/")) {
                            if (!rateLimitService.isAllowed("ws:notify:" + username, RateLimitService.LimitType.WEBSOCKET_MESSAGE)) {
                                log.warn("WebSocket message rate limit exceeded for user: {}", username);
                                throw new BadCredentialsException("WebSocket message rate limit exceeded");
                            }
                        }
                    }
                }
            }

            case SUBSCRIBE -> {

                // Rate limit subscriptions per user
                String subUsername = getUsernameFromSession(sessionAttributes);
                if (subUsername != null) {
                    if (!rateLimitService.isAllowed("ws:subscribe:" + subUsername, RateLimitService.LimitType.WEBSOCKET_SUBSCRIBE)) {
                        log.warn("WebSocket subscribe rate limit exceeded for user: {}", subUsername);
                        throw new BadCredentialsException("WebSocket subscribe rate limit exceeded");
                    }
                }
            }

            // case HEARTBEAT:
            case DISCONNECT, UNSUBSCRIBE -> {}
            case null, default -> {}
        }

        return message;
    }

    private String extractIpFromAccessor(StompHeaderAccessor accessor) {
        // Try native headers first (X-Forwarded-For from initial HTTP handshake)
        List<String> forwarded = accessor.getNativeHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.getFirst().split(",")[0].trim();
        }

        List<String> realIp = accessor.getNativeHeader("X-Real-IP");
        if (realIp != null && !realIp.isEmpty()) {
            return realIp.getFirst().trim();
        }

        // Fallback: check session attributes (stored during CONNECT)
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes != null && sessionAttributes.containsKey("ws_client_ip")) {
            return String.valueOf(sessionAttributes.get("ws_client_ip"));
        }

        return "unknown";
    }

    private String extractAuthorizationHeader(StompHeaderAccessor accessor) {
        List<String> headers = accessor.getNativeHeader("Authorization");
        if (headers == null || headers.isEmpty()) {
            headers = accessor.getNativeHeader("authorization");
        }
        return (headers != null && !headers.isEmpty()) ? headers.getFirst() : null;
    }

    private String getUsernameFromSession(Map<String, Object> sessionAttributes) {
        if (sessionAttributes == null) {
            return null;
        }
        Object userId = sessionAttributes.get(SESSION_USER_ID_KEY);
        return userId != null ? userId.toString() : null;
    }
}