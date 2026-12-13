package com.cinematography.adminapi.cinematography.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.cinematography.adminapi.cinematography.config.OtpProperties;
import com.cinematography.adminapi.cinematography.entities.OtpRateLimitValue;
import com.cinematography.adminapi.cinematography.enums.OtpRateLimitType;
import com.cinematography.adminapi.cinematography.repository.OtpRateLimitRepository;
import com.cinematography.core.constants.CommonResponseCodes;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OtpRateLimitService {

    private static final String SYSTEM = "SYSTEM";

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private final OtpRateLimitRepository otpRateLimitRepository;

    private final OtpProperties otpProperties;

    @PostConstruct
    public void validateConfiguration() {

        OtpProperties.RateLimit config =
                otpProperties.getRateLimit();

        validateLimit(
                config.getIpSendMaxRequests(),
                config.getIpSendWindowSeconds()
        );

        validateLimit(
                config.getIpVerifyMaxRequests(),
                config.getIpVerifyWindowSeconds()
        );

        validateLimit(
                config.getDestinationSendMaxRequests(),
                config.getDestinationSendWindowSeconds()
        );

        if (otpProperties.isEnabled()) {
            getSecretKey();
        }
    }

    private void validateLimit(
            int maxRequests,
            int windowSeconds) {

        if (maxRequests <= 0 || windowSeconds <= 0) {
            throw new IllegalStateException(
                "Invalid OTP rate limit configuration."
            );
        }
    }

    /**
     * Combined send and resend limit for an IP address.
     */
    @Transactional(
        propagation = Propagation.REQUIRES_NEW
    )
    public boolean allowIpSend(String clientIp) {

        OtpProperties.RateLimit config =
                otpProperties.getRateLimit();

        return consumeRequest(
                OtpRateLimitType.IP_SEND,
                clientIp,
                config.getIpSendMaxRequests(),
                config.getIpSendWindowSeconds()
        );
    }

    /**
     * Verification request limit for an IP address.
     */
    @Transactional(
        propagation = Propagation.REQUIRES_NEW
    )
    public boolean allowIpVerify(String clientIp) {

        OtpProperties.RateLimit config =
                otpProperties.getRateLimit();

        return consumeRequest(
                OtpRateLimitType.IP_VERIFY,
                clientIp,
                config.getIpVerifyMaxRequests(),
                config.getIpVerifyWindowSeconds()
        );
    }

    /**
     * Combined send and resend limit for a destination.
     */
    @Transactional(
        propagation = Propagation.REQUIRES_NEW
    )
    public boolean allowDestinationSend(
            String destination) {

        OtpProperties.RateLimit config =
                otpProperties.getRateLimit();

        return consumeRequest(
                OtpRateLimitType.DESTINATION_SEND,
                destination,
                config.getDestinationSendMaxRequests(),
                config.getDestinationSendWindowSeconds()
        );
    }

    private boolean consumeRequest(
            OtpRateLimitType limitType,
            String value,
            int maxRequests,
            int windowSeconds) {

        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(
                "Rate limit identifier is required."
            );
        }

        String keyHash = generateKeyHash(
                limitType,
                value
        );

        OtpRateLimitValue rateLimit =
                otpRateLimitRepository.findForUpdate(
                        limitType.name(),
                        keyHash
                ).orElse(null);

        LocalDateTime now =
                LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID);

        // First request
        if (rateLimit == null) {

            rateLimit = OtpRateLimitValue.builder()
                    .limitType(limitType)
                    .keyHash(keyHash)
                    .requestCount(1)
                    .windowStart(now)
                    .expiresAt(
                        now.plusSeconds(windowSeconds)
                    )
                    .build();

            rateLimit.setCreatedAt(now);
            rateLimit.setCreatedBy(SYSTEM);

            otpRateLimitRepository.saveAndFlush(
                    rateLimit
            );

            return true;
        }

        // Previous rate limit window has expired
        if (!rateLimit.getExpiresAt().isAfter(now)) {

            rateLimit.setRequestCount(1);

            rateLimit.setWindowStart(now);

            rateLimit.setExpiresAt(
                    now.plusSeconds(windowSeconds)
            );

            rateLimit.setModifiedAt(now);
            rateLimit.setModifiedBy(SYSTEM);

            otpRateLimitRepository.saveAndFlush(
                    rateLimit
            );

            return true;
        }

        // Maximum requests reached
        if (rateLimit.getRequestCount() >= maxRequests) {

            return false;
        }

        // Increment existing counter
        rateLimit.setRequestCount(
                rateLimit.getRequestCount() + 1
        );

        rateLimit.setModifiedAt(now);
        rateLimit.setModifiedBy(SYSTEM);

        otpRateLimitRepository.saveAndFlush(
                rateLimit
        );

        return true;
    }

    /**
     * Generate a keyed hash instead of storing
     * the original IP address or email address.
     */
    private String generateKeyHash(
            OtpRateLimitType limitType,
            String value) {

        try {

            String normalizedValue = value.trim()
                    .toLowerCase(Locale.ROOT);

            String input = String.join(
                    "|",
                    "OTP_RATE_LIMIT_V1",
                    limitType.name(),
                    normalizedValue
            );

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            mac.init(
                new SecretKeySpec(
                    getSecretKey(),
                    HMAC_ALGORITHM
                )
            );

            byte[] hash = mac.doFinal(
                input.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {

            throw new IllegalStateException(
                "Unable to generate rate limit key.",
                exception
            );
        }
    }

    private byte[] getSecretKey() {

        String secretKey =
                otpProperties.getSecretKey();

        if (!StringUtils.hasText(secretKey)) {

            throw new IllegalStateException(
                "OTP secret key is not configured."
            );
        }

        byte[] decodedKey =
                Base64.getDecoder().decode(secretKey);

        if (decodedKey.length < 32) {

            throw new IllegalStateException(
                "OTP secret key must be at least 32 bytes."
            );
        }

        return decodedKey;
    }

    /**
     * Remove expired rate limit records.
     */
    @Transactional
    public int cleanupExpiredRateLimits() {

        return otpRateLimitRepository
                .deleteExpiredRateLimits(
                    LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID)
                );
    }
}