package com.velas.transitAds.consumer;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ApplicationStatusEmailConsumerTest {

    @InjectMocks
    private ApplicationStatusEmailConsumer applicationStatusEmailConsumer;

    @Disabled
    @Test
    void handle_shouldLogEmailEvent() {
        ApplicationStatusChangedEvent event = new ApplicationStatusChangedEvent(
                "campaign123",
                "driver456",
                "company789",
                ApplicationStatus.ACCEPTED,
                null
        );

        applicationStatusEmailConsumer.handle(event);
    }
}
