package com.velas.transitAds.dto.response;

import com.velas.transitAds.core.domain.CampaignStatus;
import com.velas.transitAds.core.domain.Vehicle;
import com.velas.transitAds.entity.Campaign;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CampaignResponse(
        String id,
        String companyId,
        List<String> applicantIds,
        String title,
        String description,
        String posterUrl,
        BigDecimal budget,
        Integer duration,
        List<Vehicle> vehicleTypesRequired,
        String targetArea,
        CampaignStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    public static CampaignResponse fromEntity(Campaign campaign) {
        return new CampaignResponse(
                campaign.getId().toString(),
                campaign.getCompanyId().toString(),
                campaign.getApplicantIds() != null
                        ? campaign.getApplicantIds().stream().map(ObjectId::toString).toList()
                        : List.of(),
                campaign.getTitle(),
                campaign.getDescription(),
                campaign.getPosterUrl(),
                campaign.getBudget(),
                campaign.getDuration(),
                campaign.getVehicleTypesRequired(),
                campaign.getTargetArea(),
                campaign.getStatus(),
                campaign.getCreatedAt(),
                campaign.getUpdatedAt()
        );
    }
}
