package com.velas.transitAds.config;

import com.velas.transitAds.security.WebSocketAuthInterceptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.handler.invocation.HandlerMethodArgumentResolver;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.security.authorization.AuthorizationEventPublisher;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.SpringAuthorizationEventPublisher;
import org.springframework.security.messaging.access.intercept.AuthorizationChannelInterceptor;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;
import org.springframework.security.messaging.context.AuthenticationPrincipalArgumentResolver;
import org.springframework.security.messaging.context.SecurityContextChannelInterceptor;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;

@Configuration
public class WebSocketSecurity implements WebSocketMessageBrokerConfigurer {

    private final ApplicationContext applicationContext;
    private final WebSocketAuthInterceptor webSocketAuthInterceptor;

    public WebSocketSecurity(
            ApplicationContext applicationContext,
            WebSocketAuthInterceptor webSocketAuthInterceptor
    ) {
        this.applicationContext = applicationContext;
        this.webSocketAuthInterceptor = webSocketAuthInterceptor;
    }

    @Bean
    public AuthorizationManager<Message<?>> webSocketAuthorizationManager() {
        return MessageMatcherDelegatingAuthorizationManager.builder()
                .simpTypeMatchers(SimpMessageType.CONNECT).authenticated()
                .simpTypeMatchers(
                        SimpMessageType.HEARTBEAT,
                        SimpMessageType.UNSUBSCRIBE,
                        SimpMessageType.DISCONNECT
                ).permitAll()
                .simpMessageDestMatchers("/app/**").hasAnyRole("DRIVER", "COMPANY")
                .simpSubscribeDestMatchers("/user/queue/**").hasAnyRole("DRIVER", "COMPANY")
                .simpSubscribeDestMatchers("/topic/**").hasAnyRole("DRIVER", "COMPANY")
                .simpTypeMatchers(SimpMessageType.MESSAGE, SimpMessageType.SUBSCRIBE).denyAll()
                .anyMessage().denyAll()
                .build();
    }

    @Override
    public void addArgumentResolvers(@NotNull List<HandlerMethodArgumentResolver> argumentResolvers) {
        argumentResolvers.add(new AuthenticationPrincipalArgumentResolver());
    }

    @Override
    public void configureClientInboundChannel(@NotNull ChannelRegistration channelRegistration) {
        AuthorizationChannelInterceptor authz =
                new AuthorizationChannelInterceptor(webSocketAuthorizationManager());
        AuthorizationEventPublisher publisher =
                new SpringAuthorizationEventPublisher(applicationContext);
        authz.setAuthorizationEventPublisher(publisher);

        // Order matters:
        // 1. Validate JWT on CONNECT and attach Principal to simpUser
        // 2. Populate SecurityContextHolder for the current message thread
        // 3. Enforce destination & frame-type rules via AuthorizationManager
        channelRegistration.interceptors(
                webSocketAuthInterceptor,
                new SecurityContextChannelInterceptor(),
                authz
        );
    }
}
