package com.cinematography.adminapi.cinematography.validator;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.cinematography.adminapi.cinematography.dtos.SendOtpDetails;
import com.cinematography.adminapi.cinematography.enums.OtpChannel;

@Component
public class SendOtpValidator implements Validator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+"
                + "@[A-Za-z0-9-]+"
                + "(\\.[A-Za-z0-9-]+)+$");

    private static final Pattern MOBILE_PATTERN =
            Pattern.compile("^\\+[1-9][0-9]{7,14}$");

    @Override
    public boolean supports(Class<?> clazz) {

        return SendOtpDetails.class
                .isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {

        if (!(target instanceof SendOtpDetails details)) {

            errors.reject(
                    "invalid.request",
                    "Invalid OTP request.");

            return;
        }

        String identifier = details.getIdentifier();

        OtpChannel otpChannel = details.getOtpChannel();

        if (!StringUtils.hasText(identifier)) {

            errors.rejectValue(
                    "identifier",
                    "identifier.required",
                    "Email or mobile number is required.");
        }

        if (otpChannel == null) {

            errors.rejectValue(
                    "otpChannel",
                    "otpChannel.required",
                    "OTP channel is required.");
        }

        if (errors.hasErrors()) {
            return;
        }

        identifier = identifier.trim();

        if (OtpChannel.EMAIL.equals(otpChannel)) {

            validateEmail(identifier, errors);

        } else if (OtpChannel.MOBILE.equals(otpChannel)) {

            validateMobile(identifier, errors);
        }
    }

    private void validateEmail(
            String email,
            Errors errors) {

        int atIndex = email.indexOf('@');

        if (email.length() > 254
                || atIndex > 64
                || !EMAIL_PATTERN.matcher(email).matches()
                || email.startsWith(".")
                || email.contains("..")
                || email.substring(0, atIndex).endsWith(".")) {

            errors.rejectValue(
                    "identifier",
                    "email.invalid",
                    "Please enter a valid email address.");
        }
    }

    private void validateMobile(
            String mobile,
            Errors errors) {

        String normalizedMobile = mobile
                .replaceAll("[\\s()\\-]", "");

        if (mobile.length() > 32
                || !MOBILE_PATTERN
                        .matcher(normalizedMobile)
                        .matches()) {

            errors.rejectValue(
                    "identifier",
                    "mobile.invalid",
                    "Please enter a valid mobile number "
                    + "with country code.");
        }
    }
}