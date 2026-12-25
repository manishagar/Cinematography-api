package com.cinematography.adminapi.cinematography.util;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.cinematography.adminapi.cinematography.config.OtpProperties;
import com.cinematography.adminapi.cinematography.enums.OtpChannel;
import com.cinematography.adminapi.cinematography.enums.OtpPurpose;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OtpUtil {

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private final OtpProperties otpProperties;


    /**
     * Validate OTP configuration during application startup.
     */
    @PostConstruct
    public void validateConfiguration() {

        if (otpProperties.getLength() < 6
                || otpProperties.getLength() > 8) {

            throw new IllegalStateException(
                    "OTP length must be between 6 and 8.");
        }

        if (otpProperties.getExpiryMinutes() <= 0
                || otpProperties.getMaxAttempts() <= 0
                || otpProperties.getResendIntervalSeconds() <= 0
                || otpProperties.getMaxRequestsPerHour() <= 0) {

            throw new IllegalStateException(
                    "Invalid OTP security configuration.");
        }

        if (otpProperties.isEnabled()
                || StringUtils.hasText(
                        otpProperties.getSecretKey())) {

            getSecretKey();
        }
    }


    /**
     * Generate a cryptographically secure numeric OTP.
     */
    public String generateOtp() {

        return generateOtp(otpProperties.getLength());
    }

    public String generateOtp(int length) {
        if (length < 6 || length > 8) throw new IllegalArgumentException("Invalid OTP length");

        StringBuilder otp = new StringBuilder(length);

        for (int i = 0; i < length; i++) {

            otp.append(SECURE_RANDOM.nextInt(10));
        }

        return otp.toString();
    }


    /**
     * Generate a unique OTP challenge ID.
     */
    public String generateChallengeId() {

        return UUID.randomUUID().toString();
    }


    /**
     * Generate an OTP digest for a specific
     * user, challenge and purpose.
     */
    public String hashOtp(
            String otp,
            String challengeId,
            Long userId,
            OtpPurpose purpose) {

        if (!isValidOtpFormat(otp)) {

            throw new IllegalArgumentException(
                    "Invalid OTP format.");
        }

        if (!StringUtils.hasText(challengeId)
                || userId == null
                || purpose == null) {

            throw new IllegalArgumentException(
                    "Invalid OTP challenge details.");
        }

        String canonicalChallengeId =
                UUID.fromString(challengeId).toString();

        String payload = String.join(
                "|",
                "OTP_V1",
                purpose.name(),
                userId.toString(),
                canonicalChallengeId,
                otp);

        return generateHmac(payload);
    }


    /**
     * Verify OTP using secure digest comparison.
     */
    public boolean verifyOtp(
            String enteredOtp,
            String challengeId,
            Long userId,
            OtpPurpose purpose,
            String storedHash) {

        if (!isValidOtpFormat(enteredOtp)
                || !StringUtils.hasText(storedHash)
                || storedHash.length() != 64) {

            return false;
        }

        try {

            String calculatedHash = hashOtp(
                    enteredOtp,
                    challengeId,
                    userId,
                    purpose);

            byte[] calculatedBytes =
                    HexFormat.of().parseHex(calculatedHash);

            byte[] storedBytes =
                    HexFormat.of().parseHex(storedHash);

            return MessageDigest.isEqual(
                    calculatedBytes,
                    storedBytes);

        } catch (IllegalArgumentException ex) {

            return false;
        }
    }


    /**
     * Validate OTP format.
     */
    public boolean isValidOtpFormat(String otp) {

        return otp != null
                && otp.length() >= 6 && otp.length() <= 8
                && otp.matches("[0-9]+");
    }


    /**
     * Generate a digest of email or mobile number.
     */
    public String hashDestination(
            String destination,
            OtpChannel channel) {

        String normalizedDestination =
                normalizeDestination(destination, channel);

        String payload = String.join(
                "|",
                "DESTINATION_V1",
                channel.name(),
                normalizedDestination);

        return generateHmac(payload);
    }


    /**
     * Normalize the registered destination.
     */
    public String normalizeDestination(
            String destination,
            OtpChannel channel) {

        if (!StringUtils.hasText(destination)
                || channel == null) {

            throw new IllegalArgumentException(
                    "Invalid OTP destination.");
        }

        if (OtpChannel.EMAIL.equals(channel)) {

            return destination.trim()
                    .toLowerCase(Locale.ROOT);
        }

        return destination.trim()
                .replaceAll("[\\s()\\-]", "");
    }


    /**
     * Mask email address.
     */
    public String maskEmail(String email) {

        if (!StringUtils.hasText(email)) {

            return "";
        }

        String normalized = email.trim();

        int atIndex = normalized.indexOf('@');

        if (atIndex <= 0
                || atIndex == normalized.length() - 1) {

            return "***";
        }

        return normalized.substring(0, 1)
                + "***"
                + normalized.substring(atIndex);
    }


    /**
     * Mask mobile number.
     */
    public String maskMobile(String mobile) {

        if (!StringUtils.hasText(mobile)) {

            return "";
        }

        String normalized =
                mobile.replaceAll("[^0-9]", "");

        if (normalized.length() <= 4) {

            return "****";
        }

        return "*".repeat(normalized.length() - 4)
                + normalized.substring(
                        normalized.length() - 4);
    }


    /**
     * Generate HMAC-SHA256 hexadecimal digest.
     */
    private String generateHmac(String payload) {

        try {

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            mac.init(new SecretKeySpec(
                    getSecretKey(),
                    HMAC_ALGORITHM));

            byte[] digest = mac.doFinal(
                    payload.getBytes(
                            StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (GeneralSecurityException ex) {

            throw new IllegalStateException(
                    "Unable to process OTP securely.",
                    ex);
        }
    }


    /**
     * Decode and validate the OTP secret key.
     */
    private byte[] getSecretKey() {

        String secretKey = otpProperties.getSecretKey();

        if (!StringUtils.hasText(secretKey)) {

            throw new IllegalStateException(
                    "OTP secret key is not configured.");
        }

        try {

            byte[] decodedKey =
                    Base64.getDecoder().decode(
                            secretKey.trim());

            if (decodedKey.length < 32) {

                throw new IllegalStateException(
                        "OTP secret key must contain "
                        + "at least 256 bits.");
            }

            return decodedKey;

        } catch (IllegalArgumentException ex) {

            throw new IllegalStateException(
                    "OTP secret key must be valid Base64.",
                    ex);
        }
    }
}