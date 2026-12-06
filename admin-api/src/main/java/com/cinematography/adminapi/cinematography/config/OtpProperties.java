package com.cinematography.adminapi.cinematography.config;

import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Component
@ConfigurationProperties(
    prefix = "microservice.security.otp"
)
public class OtpProperties {

    private boolean enabled = false;

    private int length = 6;

    private int expiryMinutes = 5;

    private int maxAttempts = 5;

    private int resendIntervalSeconds = 60;

    private int maxRequestsPerHour = 5;

    private boolean emailEnabled = true;

    private boolean mobileEnabled = false;

    private Set<Long> allowedRoleIds = new HashSet<>();

    private String jwtIssuer;

    @ToString.Exclude
    private String secretKey;

    // Newly added rate limit configuration
    private RateLimit rateLimit = new RateLimit();

    @Getter
    @Setter
    @ToString
    public static class RateLimit {

        private int ipSendMaxRequests = 20;

        private int ipSendWindowSeconds = 3600;

        private int ipVerifyMaxRequests = 30;

        private int ipVerifyWindowSeconds = 60;

        private int destinationSendMaxRequests = 5;

        private int destinationSendWindowSeconds = 3600;
    }
}