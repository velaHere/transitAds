package com.velas.transitAds.config;

import com.velas.transitAds.config.property.AppProperties;
import com.velas.transitAds.service.WebSocketSessionRegistry;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AppProperties appProperties;
    private final WebSocketSessionRegistry sessionRegistry;
    private TaskScheduler messageBrokerTaskScheduler;

    @Autowired
    public WebSocketConfig(AppProperties appProperties, WebSocketSessionRegistry sessionRegistry) {
        this.appProperties = appProperties;
        this.sessionRegistry = sessionRegistry;
    }

    @Autowired
    public void setMessageBrokerTaskScheduler(
            @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler messageBrokerTaskScheduler
    ) {
        this.messageBrokerTaskScheduler = messageBrokerTaskScheduler;
    }

    @Override
    public void registerStompEndpoints(@NotNull StompEndpointRegistry registry) {
        String[] allowedOrigins = appProperties.security()
                .cors()
                .allowedOrigins()
                .toArray(String[]::new);

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins);

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(@NotNull MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(new long[]{10000, 10000})
                .setTaskScheduler(messageBrokerTaskScheduler);

        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureWebSocketTransport(@NotNull WebSocketTransportRegistration registration) {
        registration.setMessageSizeLimit(64 * 1024);     // 64 KB max inbound STOMP message
        registration.setSendBufferSizeLimit(512 * 1024); // 512 KB max outbound buffer per session
        registration.setSendTimeLimit(20 * 1000);        // 20s max send timeout

        registration.addDecoratorFactory(handler -> new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(@NotNull WebSocketSession session) throws Exception {
                sessionRegistry.registerTransport(session);
                super.afterConnectionEstablished(session);
            }

            @Override
            public void afterConnectionClosed(
                    @NotNull WebSocketSession session,
                    @NotNull CloseStatus closeStatus
            ) throws Exception {
                sessionRegistry.unregisterTransport(session);
                super.afterConnectionClosed(session, closeStatus);
            }
        });
    }
}