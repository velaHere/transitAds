package com.velas.transitAds.consumer;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ApplicationStatusBudgetConsumer {

    @SuppressWarnings("unused")
    @KafkaListener(topics = "application-status-changed", groupId = "budget-service")
    public void handle(ApplicationStatusChangedEvent event) {
        if (event.getStatus() == ApplicationStatus.ACCEPTED) {
            log.info("Deducting budget for company {} on campaign {}",
                    event.getCompanyId(), event.getCampaignId());
            // TODO: deduct company budget
        }
    }
}
