package com.velas.transitAds.event;

import com.velas.transitAds.core.domain.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ApplicationStatusChangedEvent {

    private String campaignId;
    private String userId;
    private String companyId;
    private ApplicationStatus status;
    private Instant occurredAt = Instant.now();
}
