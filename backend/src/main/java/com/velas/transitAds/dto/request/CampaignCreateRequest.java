package com.velas.transitAds.dto.request;

import com.velas.transitAds.core.domain.Vehicle;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CampaignCreateRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 500) String posterUrl,
        @NotNull @Positive(message = "Budget must be positive") BigDecimal budget,
        @NotNull @Positive(message = "Duration must be positive") Integer duration,
        @NotNull @NotEmpty List<@NotNull Vehicle> vehicleTypesRequired,
        @NotBlank @Size(max = 200) String targetArea
) {
}