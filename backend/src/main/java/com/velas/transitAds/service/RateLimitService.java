package com.velas.transitAds.service;

import com.velas.transitAds.repository.RateLimitRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RateLimitService {

    public enum LimitType {
        // Auth
        LOGIN(5, 900),           // 5 attempts per 15 minutes per user
        IP_LOGIN(5, 900),        // 5 attempts per 15 minutes per IP
        REGISTER(3, 3600),       // 3 attempts per hour per IP
        REFRESH(5, 900),         // 5 refresh attempts per 15 minutes per IP
        LOGOUT(10, 3600),        // 10 logout attempts per hour per IP
        VERIFY_OTP(10, 300),     // 10 OTP verify attempts per 5 minutes per user
        RESEND_OTP(5, 3600),     // 5 OTP resend attempts per hour per IP

        // Campaigns
        CAMPAIGN_CREATE(10, 3600),       // 10 per hour per company
        IP_CAMPAIGN_CREATE(10, 3600),    // 10 per hour per IP
        CAMPAIGN_APPLY(20, 3600),        // 20 per hour per driver
        IP_CAMPAIGN_APPLY(20, 3600),     // 20 per hour per IP
        CAMPAIGN_STATUS_UPDATE(10, 3600), // 10 per hour per company
        IP_CAMPAIGN_STATUS_UPDATE(10, 3600), // 10 per hour per IP
        CAMPAIGN_APPLICANTS_VIEW(30, 3600), // 30 per hour per company
        IP_CAMPAIGN_APPLICANTS_VIEW(30, 3600), // 30 per hour per IP

        // General
        GENERAL_API(100, 3600),  // 100 requests per hour per IP (catch-all)

        // Websocket
        WEBSOCKET_CONNECT(20, 3600),      // 20 WS connects per hour per IP
        WEBSOCKET_MESSAGE(100, 3600),     // 100 messages per hour per user
        WEBSOCKET_BROADCAST(20, 3600),    // 20 broadcasts per hour per user
        WEBSOCKET_SUBSCRIBE(50, 3600);    // 50 subscriptions per hour per user


        private final long limit;
        private final long windowSeconds;

        LimitType(long limit, long windowSeconds) {
            this.limit = limit;
            this.windowSeconds = windowSeconds;
        }
    }

    private final RateLimitRepository rateLimitRepository;

    @Autowired
    public RateLimitService(RateLimitRepository rateLimitRepository) {
        this.rateLimitRepository = rateLimitRepository;
    }

    public boolean isAllowed(String key, LimitType type) {
        long result = rateLimitRepository.checkAndIncrement(key, type.limit, type.windowSeconds);
        if (result <= 0) {
            log.warn("Rate limit exceeded for key={} type={}", key, type);
            return false;
        }
        return true;
    }

    public boolean isAllowedByIp(String ip, LimitType type) {
        return isAllowed("ip:" + ip, type);
    }

    public void reset(String key) {
        rateLimitRepository.reset(key);
    }
}
