package com.velas.transitAds.service;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.core.domain.CampaignStatus;
import com.velas.transitAds.dto.request.CampaignCreateRequest;
import com.velas.transitAds.dto.response.CampaignApplicationResponse;
import com.velas.transitAds.dto.response.CampaignResponse;
import com.velas.transitAds.dto.response.WsResponse;
import com.velas.transitAds.entity.Campaign;
import com.velas.transitAds.entity.CampaignApplication;
import com.velas.transitAds.event.ApplicationStatusChangedEvent;
import com.velas.transitAds.exception.ApiException;
import com.velas.transitAds.repository.CampaignApplicationRepository;
import com.velas.transitAds.repository.CampaignRepository;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignApplicationRepository campaignApplicationRepository;
    private final WebSocketMessageService messageService;
    private final KafkaTemplate<String, ApplicationStatusChangedEvent> kafkaTemplate;

    @Autowired
    public CampaignService(
            CampaignRepository campaignRepository,
            CampaignApplicationRepository campaignApplicationRepository,
            WebSocketMessageService messageService,
            KafkaTemplate<String, ApplicationStatusChangedEvent> kafkaTemplate
    ) {
        this.campaignRepository = campaignRepository;
        this.campaignApplicationRepository = campaignApplicationRepository;
        this.messageService = messageService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional(
            transactionManager = "mongoTransactionManager",
            rollbackFor = Exception.class
    )
    public CampaignResponse createCampaign(CampaignCreateRequest request, String companyId) {
        ObjectId companyObjectId = new ObjectId(companyId);

        Campaign campaign = Campaign.builder()
                .id(new ObjectId())
                .companyId(companyObjectId)
                .applicantIds(List.of())
                .title(request.title())
                .description(request.description())
                .posterUrl(request.posterUrl())
                .budget(request.budget())
                .duration(request.duration())
                .vehicleTypesRequired(request.vehicleTypesRequired())
                .targetArea(request.targetArea())
                .status(CampaignStatus.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        Campaign saved = campaignRepository.save(campaign);
        log.info("Campaign created: id={} by company={}", saved.getId(), companyId);
        return CampaignResponse.fromEntity(saved);
    }

    public List<CampaignResponse> getActiveCampaigns() {
        List<Campaign> campaigns = campaignRepository.findByStatus(CampaignStatus.ACTIVE);
        return campaigns.stream()
                .map(CampaignResponse::fromEntity)
                .toList();
    }

    public CampaignResponse applyToCampaign(String campaignId, String userId) {

        ObjectId campaignObjectId = new ObjectId(campaignId);
        ObjectId userObjectId = new ObjectId(userId);

        Campaign campaign = campaignRepository.findById(campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));

        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "CAMPAIGN_NOT_ACTIVE",
                    "You can only apply to active campaigns",
                    Map.of()
            );
        }

        // Check if already applied
        if (campaign.getApplicantIds() != null && campaign.getApplicantIds().contains(userObjectId)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "ALREADY_APPLIED",
                    "You have already applied to this campaign",
                    Map.of()
            );
        }

        campaignRepository.addApplicant(campaignObjectId, userObjectId);
        // Fetch updated campaign to return current state
        Campaign updated = campaignRepository.findById(campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));
        return CampaignResponse.fromEntity(updated);
    }

    public List<CampaignResponse> getCampaignsByCompany(String companyId) {
        ObjectId companyObjectId = new ObjectId(companyId);
        List<Campaign> campaigns = campaignRepository.findByCompanyId(companyObjectId);
        return campaigns.stream()
                .map(CampaignResponse::fromEntity)
                .toList();
    }

    public CampaignResponse updateCampaignStatus(String campaignId, CampaignStatus newStatus, String companyId) {
        ObjectId campaignObjectId = new ObjectId(campaignId);
        ObjectId companyObjectId = new ObjectId(companyId);

        Campaign campaign = campaignRepository.findById(campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));

        // Security: only the company that owns this campaign can change its status
        if (!campaign.getCompanyId().equals(companyObjectId)) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_CAMPAIGN_OWNER",
                    "You do not own this campaign",
                    Map.of()
            );
        }

        campaign.setStatus(newStatus);
        campaign.setUpdatedAt(Instant.now());

        Campaign updated = campaignRepository.save(campaign);
        return CampaignResponse.fromEntity(updated);
    }

    public List<CampaignApplicationResponse> getApplicantsForCampaign(String campaignId, String companyId) {
        ObjectId campaignObjectId = new ObjectId(campaignId);
        ObjectId companyObjectId = new ObjectId(companyId);

        Campaign campaign = campaignRepository.findById(campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));

        if(!campaign.getCompanyId().equals(companyObjectId)) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_CAMPAIGN_OWNER",
                    "You do not own this campaign",
                    Map.of()
            );
        }

        List<CampaignApplication> applications = campaignApplicationRepository.findByCampaignId(campaignObjectId);
        return applications.stream()
                .map(CampaignApplicationResponse::fromEntity)
                .toList();
    }

    public CampaignApplicationResponse updateApplicationStatus(
            String campaignId,
            String userId,
            ApplicationStatus newStatus,
            String companyId
    ) {
        ObjectId campaignObjectId = new ObjectId(campaignId);
        ObjectId userObjectId = new ObjectId(userId);
        ObjectId companyObjectId = new ObjectId(companyId);

        Campaign campaign = campaignRepository.findById(campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));
        if (!campaign.getCompanyId().equals(companyObjectId)) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_CAMPAIGN_OWNER",
                    "You do not own this campaign",
                    Map.of()
            );
        }

        CampaignApplication application = campaignApplicationRepository.findByUserIdAndCampaignId(userObjectId, campaignObjectId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "APPLICATION_NOT_FOUND",
                        "No application found for this user on this campaign",
                        Map.of()
                ));

        application.setStatus(newStatus);
        application.setUpdatedAt(Instant.now());

        CampaignApplication updated = campaignApplicationRepository.save(application);

        messageService.sendToUser(
                userId,
                "/notifications",
                WsResponse.success(
                        "APPLICATION_STATUS_CHANGED",
                        "Your application status has been updated to " + newStatus,
                        Map.of("campaignId", campaignId, "status", newStatus.name())
                )
        );

        // 📡 Publish Kafka event for async downstream processing
        kafkaTemplate.send("application-status-changed", userId, new ApplicationStatusChangedEvent(
                campaignId,
                userId,
                campaign.getCompanyId().toString(),
                newStatus,
                Instant.now()
        ));

        return CampaignApplicationResponse.fromEntity(updated);
    }

    public List<CampaignApplicationResponse> getApplicationsByUser(String userId) {
        ObjectId userObjectId = new ObjectId(userId);
        List<CampaignApplication> applications = campaignApplicationRepository.findByUserId(userObjectId);
        return applications.stream()
                .map(CampaignApplicationResponse::fromEntity)
                .toList();
    }

    public CampaignResponse getCampaignById(String id) {
        ObjectId campaignId = new ObjectId(id);
        return campaignRepository.findById(campaignId)
                .map(CampaignResponse::fromEntity)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "CAMPAIGN_NOT_FOUND",
                        "Campaign not found",
                        Map.of()
                ));
    }
}
