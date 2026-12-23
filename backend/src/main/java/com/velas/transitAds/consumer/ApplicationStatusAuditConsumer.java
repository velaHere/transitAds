package com.velas.transitAds.consumer;

import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ApplicationStatusAuditConsumer {

    @SuppressWarnings("unused")
    @KafkaListener(topics = "application-status-changed", groupId = "audit-service")
    public void handle(ApplicationStatusChangedEvent event) {
        log.info("AUDIT: company {} changed driver {} application on campaign {} to {} at {}",
                event.getCompanyId(), event.getUserId(), event.getCampaignId(),
                event.getStatus(), event.getOccurredAt());
        // TODO: write to audit collection in MongoDB
    }
}
