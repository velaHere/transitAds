package com.velas.transitAds.consumer;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ApplicationStatusEarningsConsumer {

    @SuppressWarnings("unused")
    @KafkaListener(topics = "application-status-changed", groupId = "earnings-service")
    public void handle(ApplicationStatusChangedEvent event) {
        if (event.getStatus() == ApplicationStatus.ACCEPTED) {
            log.info("Adding earnings for driver {} on campaign {}",
                    event.getUserId(), event.getCampaignId());
            // TODO: add driver earnings
        }
    }
}
