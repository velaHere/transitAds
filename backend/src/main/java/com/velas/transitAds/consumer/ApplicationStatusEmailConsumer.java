package com.velas.transitAds.consumer;

import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ApplicationStatusEmailConsumer {

    @SuppressWarnings("unused")
    @KafkaListener(topics = "application-status-changed", groupId = "email-service")
    public void handle(ApplicationStatusChangedEvent event) {
        log.info("Sending email to user {}: application {} status -> {}",
                event.getUserId(), event.getCampaignId(), event.getStatus());
        // TODO: call EmailService to send actual email
    }
}
