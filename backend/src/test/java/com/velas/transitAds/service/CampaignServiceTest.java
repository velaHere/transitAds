package com.velas.transitAds.service;

import com.velas.transitAds.core.domain.ApplicationStatus;
import com.velas.transitAds.core.domain.CampaignStatus;
import com.velas.transitAds.core.domain.Vehicle;
import com.velas.transitAds.dto.request.CampaignCreateRequest;
import com.velas.transitAds.dto.response.CampaignApplicationResponse;
import com.velas.transitAds.dto.response.CampaignResponse;
import com.velas.transitAds.entity.Campaign;
import com.velas.transitAds.entity.CampaignApplication;
import com.velas.transitAds.repository.CampaignApplicationRepository;
import com.velas.transitAds.repository.CampaignRepository;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.bson.assertions.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CampaignServiceTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private CampaignApplicationRepository campaignApplicationRepository;

    @InjectMocks
    private CampaignService campaignService;

    @Disabled
    @Test
    void createCampaign_shouldSaveWithCompanyIdAndActiveStatus() {
        CampaignCreateRequest request = new CampaignCreateRequest(
                "Summer Ads",
                "Drive through Jaipur",
                "https://example.com/poster.jpg",
                BigDecimal.valueOf(50000),
                30,
                List.of(Vehicle.AUTO),
                "Malviya Nagar, Jaipur"
        );
        String companyId = "64a1b2c3d4e5f6a7b8c9d0e1";
        when(campaignRepository.save(any(Campaign.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        CampaignResponse response = campaignService.createCampaign(request, companyId);
        assertNotNull(response);
        assertEquals("Summer Ads", response.title());
        assertEquals(CampaignStatus.ACTIVE, response.status());
        assertEquals(companyId, response.companyId());
        verify(campaignRepository).save(any(Campaign.class));
    }

    @Disabled
    @Test
    void getApplicationsByUser_shouldReturnDriverApplications() {
        ObjectId userId = new ObjectId();

        CampaignApplication application = CampaignApplication.builder()
                .id(new ObjectId())
                .campaignId(new ObjectId())
                .userId(userId)
                .status(ApplicationStatus.PENDING)
                .build();

        when(campaignApplicationRepository.findByUserId(userId)).
                thenReturn(List.of(application));

        List<CampaignApplicationResponse> responses = campaignService.getApplicationsByUser(userId.toString());

        assertEquals(1, responses.size());
        assertEquals(ApplicationStatus.PENDING, responses.getFirst().status());
    }
}
