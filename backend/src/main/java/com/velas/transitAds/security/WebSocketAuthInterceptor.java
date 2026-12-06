package com.velas.transitAds.security;

import com.velas.transitAds.entity.AuthenticatedUser;
import com.velas.transitAds.service.AccessTokenService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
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

    @Autowired
    public WebSocketAuthInterceptor(
            AccessTokenService accessTokenService,
            UserDetailsService userDetailsService
    ) {
        this.accessTokenService = accessTokenService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(@NotNull Message<?> message, @NotNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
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

            Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
            if (sessionAttributes != null) {
                sessionAttributes.put(SESSION_USER_ID_KEY, userDetails.id());
            }

            log.info("STOMP connection authenticated successfully for user: {}", username);
        }

        return message;
    }

    private String extractAuthorizationHeader(StompHeaderAccessor accessor) {
        List<String> headers = accessor.getNativeHeader("Authorization");
        if (headers == null || headers.isEmpty()) {
            headers = accessor.getNativeHeader("authorization");
        }
        return (headers != null && !headers.isEmpty()) ? headers.getFirst() : null;
    }
}