package com.cinematography.adminapi.cinematography.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.cinematography.adminapi.cinematography.config.OtpProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class OtpEmailDeliveryService {

    private final EmailService emailService;

    private final OtpProperties otpProperties;

    private final OtpTransactionService otpTransactionService;

    /**
     * Deliver OTP email using a dedicated asynchronous executor.
     */
    @Async("otpEmailExecutor")
    public void deliverOtp(
            OtpTransactionService.OtpDelivery delivery) {

        boolean delivered = false;

        try {

            if (!java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")).isBefore(delivery.expiresAt())) {
                updateDeliveryStatus(delivery.challengeId(), false);
                return;
            }
            emailService.sendLoginOtpEmail(
                    delivery.email(),
                    delivery.name(),
                    delivery.otp(),
                    delivery.policy().expiryMinutes());

            delivered = true;

        } catch (RuntimeException ex) {

            // Never log OTP, email address or SMTP credentials.
            log.warn("OTP email delivery failed.");
        }

        updateDeliveryStatus(
                delivery.challengeId(),
                delivered);
    }

    /**
     * Update OTP delivery status using a separate transaction.
     */
    public void updateDeliveryStatus(
            String challengeId,
            boolean delivered) {

        try {

            otpTransactionService.updateDeliveryStatus(
                    challengeId,
                    delivered);

        } catch (RuntimeException ex) {

            log.error("Unable to update OTP delivery status.");
        }
    }

    /**
     * Mark OTP delivery as failed when the executor
     * rejects an email task.
     */
    public void handleRejectedDelivery(
            String challengeId) {

        log.warn("OTP email task rejected by executor.");

        updateDeliveryStatus(
                challengeId,
                false);
    }
}