package com.velas.transitAds.dto.response;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.entity.CampaignApplication;

import java.time.Instant;

public record CampaignApplicationResponse(
        String id,
        String campaignId,
        String userId,
        ApplicationStatus status,
        Instant appliedAt,
        Instant updatedAt
) {
    public static CampaignApplicationResponse fromEntity(CampaignApplication application) {
        return new CampaignApplicationResponse(
                application.getId().toString(),
                application.getCampaignId().toString(),
                application.getUserId().toString(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getUpdatedAt()
        );
    }
}
