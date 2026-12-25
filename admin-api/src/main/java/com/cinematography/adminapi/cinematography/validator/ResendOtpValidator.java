package com.cinematography.adminapi.cinematography.validator;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.cinematography.adminapi.cinematography.dtos.ResendOtpDetails;

@Component
public class ResendOtpValidator implements Validator {

    @Override
    public boolean supports(Class<?> clazz) {

        return ResendOtpDetails.class
                .isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {

        if (!(target instanceof ResendOtpDetails details)) {

            errors.reject(
                    "invalid.request",
                    "Invalid resend OTP request.");

            return;
        }

        String challengeId = details.getChallengeId();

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