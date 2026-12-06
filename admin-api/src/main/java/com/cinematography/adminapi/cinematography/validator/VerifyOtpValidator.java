package com.cinematography.adminapi.cinematography.validator;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.cinematography.adminapi.cinematography.dtos.VerifyOtpDetails;
import com.cinematography.adminapi.cinematography.util.OtpUtil;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class VerifyOtpValidator implements Validator {

    private final OtpUtil otpUtil;

    @Override
    public boolean supports(Class<?> clazz) {

        return VerifyOtpDetails.class
                .isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {

        if (!(target instanceof VerifyOtpDetails details)) {

            errors.reject(
                    "invalid.request",
                    "Invalid OTP verification request.");

            return;
        }

        validateChallengeId(
                details.getChallengeId(),
                errors);

        validateOtp(
                details.getOtp(),
                errors);
    }

    private void validateChallengeId(
            String challengeId,
            Errors errors) {

        if (!StringUtils.hasText(challengeId)) {

            errors.rejectValue(
                    "challengeId",
                    "challengeId.required",
                    "Challenge ID is required.");

            return;
        }

        if (!isValidChallengeId(challengeId)) {

            errors.rejectValue(
                    "challengeId",
                    "challengeId.invalid",
                    "Invalid challenge ID.");
        }
    }

    private void validateOtp(
            String otp,
            Errors errors) {

        if (!StringUtils.hasText(otp)) {

            errors.rejectValue(
                    "otp",
                    "otp.required",
                    "OTP is required.");

            return;
        }

        if (!otpUtil.isValidOtpFormat(otp)) {

            errors.rejectValue(
                    "otp",
                    "otp.invalid",
                    "Please enter a valid OTP.");
        }
    }

    private boolean isValidChallengeId(
            String challengeId) {

        try {

            return challengeId.length() == 36
                    && UUID.fromString(challengeId)
                            .toString()
                            .equalsIgnoreCase(challengeId);

        } catch (IllegalArgumentException ex) {

            return false;
        }
    }
}