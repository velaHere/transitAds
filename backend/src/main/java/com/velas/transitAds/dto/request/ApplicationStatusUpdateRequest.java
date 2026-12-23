package com.velas.transitAds.dto.request;

import com.velas.transitAds.core.domain.ApplicationStatus;

public record ApplicationStatusUpdateRequest(
        ApplicationStatus status
) {
}

