package com.velas.transitAds.controller;

import com.velas.transitAds.dto.request.ApplicationStatusUpdateRequest;
import com.velas.transitAds.dto.request.CampaignCreateRequest;
import com.velas.transitAds.dto.request.CampaignStatusUpdateRequest;
import com.velas.transitAds.dto.response.ApiError;
import com.velas.transitAds.dto.response.ApiResponse;
import com.velas.transitAds.dto.response.CampaignApplicationResponse;
import com.velas.transitAds.dto.response.CampaignResponse;
import com.velas.transitAds.entity.AuthenticatedUser;
import com.velas.transitAds.service.CampaignService;
import com.velas.transitAds.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.velas.transitAds.controller.AuthController.extractClientIp;

@Slf4j
@RestController
@RequestMapping("/campaigns")
public class CampaignController {

    private final CampaignService campaignService;
    private final RateLimitService rateLimitService;

    @Autowired
    public CampaignController(
            CampaignService campaignService,
            RateLimitService rateLimitService
    ) {
        this.campaignService = campaignService;
        this.rateLimitService = rateLimitService;
    }

    @GetMapping("/active")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<List<CampaignResponse>>> getActiveCampaigns(
            HttpServletRequest request
    ) {

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:general:" + ip, RateLimitService.LimitType.GENERAL_API)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many requests. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        List<CampaignResponse> activeCampaigns = campaignService.getActiveCampaigns();
        return ResponseEntity.ok(
                ApiResponse.success("Active campaigns fetched successfully", activeCampaigns)
        );
    }

    @GetMapping("/my-applications")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<List<CampaignApplicationResponse>>> getMyApplications(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:general:" + ip, RateLimitService.LimitType.GENERAL_API)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many requests. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        List<CampaignApplicationResponse> applications = campaignService.getApplicationsByUser(user.id());
        return ResponseEntity.ok(
                ApiResponse.success("My applications fetched successfully", applications)
        );
    }

    @PostMapping("/{campaignId}/apply")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<CampaignResponse>> applyToCampaign(
            @PathVariable String campaignId,
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String applyKey = "campaign:apply:" + user.id();
        if(!rateLimitService.isAllowed(applyKey, RateLimitService.LimitType.CAMPAIGN_APPLY)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many campaign application attempts. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        String ipKey = "ip:campaign:apply:" + extractClientIp(request);
        if(!rateLimitService.isAllowed(ipKey, RateLimitService.LimitType.IP_CAMPAIGN_APPLY)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many campaign application attempts from this IP. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        CampaignResponse response = campaignService.applyToCampaign(campaignId, user.id());
        return ResponseEntity.ok(
                ApiResponse.success("Applied to campaign successfully", response)
        );
    }

    @PostMapping
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<CampaignResponse>> createCampaign(
            @Valid @RequestBody CampaignCreateRequest requestBody,
            @AuthenticationPrincipal AuthenticatedUser company,
            HttpServletRequest request
    ) {

        String campaignKey = "campaign:create:" + company.id();
        if(!rateLimitService.isAllowed(campaignKey, RateLimitService.LimitType.CAMPAIGN_CREATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many campaign creation attempts. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        String ipKey = "ip:campaign:create:"+ extractClientIp(request);
        if(!rateLimitService.isAllowed(ipKey, RateLimitService.LimitType.IP_CAMPAIGN_CREATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many campaign creation attempts from this IP. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        CampaignResponse response = campaignService.createCampaign(requestBody, company.id());
        log.info("Company {} created a campaign", company.getUsername());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Campaign created successfully", response));
    }

    @GetMapping("/my-campaigns")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<List<CampaignResponse>>> getCampaigns(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:general:" + ip, RateLimitService.LimitType.GENERAL_API)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many requests. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        List<CampaignResponse> campaigns = campaignService.getCampaignsByCompany(user.id());
        return ResponseEntity.ok(
                ApiResponse.success("Your campaigns fetched successfully", campaigns)
        );
    }

    @PutMapping("/{campaignId}/status")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<CampaignResponse>> updateCampaignStatus(
            @PathVariable String campaignId,
            @Valid @RequestBody CampaignStatusUpdateRequest requestBody,
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String statusKey = "campaign:status:" + user.id();
        if (!rateLimitService.isAllowed(statusKey, RateLimitService.LimitType.CAMPAIGN_STATUS_UPDATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many status update attempts. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:campaign:status:" + ip, RateLimitService.LimitType.IP_CAMPAIGN_STATUS_UPDATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many status update attempts from this IP. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        CampaignResponse response = campaignService.updateCampaignStatus(
                campaignId,
                requestBody.status(),
                user.id()
        );
        return ResponseEntity.ok(
                ApiResponse.success("Campaign status updated successfully", response)
        );
    }

    @GetMapping("/{campaignId}/applicants")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<List<CampaignApplicationResponse>>> getApplicants(
            @PathVariable String campaignId,
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String applicantsKey = "campaign:applicants:" + user.id();
        if (!rateLimitService.isAllowed(applicantsKey, RateLimitService.LimitType.CAMPAIGN_APPLICANTS_VIEW)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many applicants view attempts. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:campaign:applicants:" + ip, RateLimitService.LimitType.IP_CAMPAIGN_APPLICANTS_VIEW)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many applicants view attempts from this IP. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        List<CampaignApplicationResponse> applicants = campaignService.getApplicantsForCampaign(campaignId, user.id());
        return ResponseEntity.ok(
                ApiResponse.success("Applicants fetched successfully", applicants)
        );
    }

    @PutMapping("/{campaignId}/applicants/{userId}/status")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<CampaignApplicationResponse>> updateApplicantStatus(
            @PathVariable String campaignId,
            @PathVariable String userId,
            @RequestBody ApplicationStatusUpdateRequest requestBody,
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest request
    ) {

        String statusKey = "campaign:status:" + user.id();
        if (!rateLimitService.isAllowed(statusKey, RateLimitService.LimitType.CAMPAIGN_STATUS_UPDATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many status update attempts. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:campaign:status:" + ip, RateLimitService.LimitType.IP_CAMPAIGN_STATUS_UPDATE)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many status update attempts from this IP. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        CampaignApplicationResponse response = campaignService.updateApplicationStatus(
                campaignId,
                userId,
                requestBody.status(),
                user.id()
        );
        return ResponseEntity.ok(
                ApiResponse.success("Applicant status updated successfully", response)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DRIVER', 'COMPANY')")
    public ResponseEntity<ApiResponse<CampaignResponse>> getCampaign(
            @PathVariable String id,
            HttpServletRequest request
    ) {

        String ip = extractClientIp(request);
        if (!rateLimitService.isAllowed("ip:general:" + ip, RateLimitService.LimitType.GENERAL_API)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(ApiResponse.failure(
                            "Too many requests. Try again later.",
                            new ApiError("RATE_LIMITED", Map.of())
                    ));
        }

        CampaignResponse response = campaignService.getCampaignById(id);
        return ResponseEntity.ok(ApiResponse.success("Campaign fetched successfully", response));
    }
}
