package com.velas.transitAds.dto.request;

import com.velas.transitAds.core.domain.CampaignStatus;

public record CampaignStatusUpdateRequest(
        CampaignStatus status
) {
}