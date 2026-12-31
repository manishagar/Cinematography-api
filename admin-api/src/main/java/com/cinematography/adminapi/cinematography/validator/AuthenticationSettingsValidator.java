package com.cinematography.adminapi.cinematography.validator;

import com.cinematography.adminapi.cinematography.dtos.*;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
public class AuthenticationSettingsValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return AuthenticationSettingsUpdateDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        AuthenticationSettingsUpdateDetails d = (AuthenticationSettingsUpdateDetails) target;
        if (d.getPasswordLoginEnabled() == null) e.rejectValue("passwordLoginEnabled", "required", "Required");
        if (!Boolean.TRUE.equals(d.getPasswordLoginEnabled()) && !Boolean.TRUE.equals(d.getEmailOtpLoginEnabled()))
            e.rejectValue("emailOtpLoginEnabled","login.required","At least one supported login method is required");
        if (d.getEmailOtpLoginEnabled() == null) e.rejectValue("emailOtpLoginEnabled", "required", "Required");
        if (d.getMobileOtpLoginEnabled() == null) e.rejectValue("mobileOtpLoginEnabled", "required", "Required");
        range(e, "maxFailedLoginAttempts", d.getMaxFailedLoginAttempts(), 3, 10);
        range(e, "accountLockDurationMinutes", d.getAccountLockDurationMinutes(), 5, 1440);
        range(e, "passwordMinLength", d.getPasswordMinLength(), 15, 64);
        range(e, "passwordMaxLength", d.getPasswordMaxLength(), 64, 256);
        if (d.getPasswordUppercaseRequired() == null) e.rejectValue("passwordUppercaseRequired", "required", "Required");
        if (d.getPasswordLowercaseRequired() == null) e.rejectValue("passwordLowercaseRequired", "required", "Required");
        if (d.getPasswordNumericRequired() == null) e.rejectValue("passwordNumericRequired", "required", "Required");
        if (d.getPasswordSpecialCharRequired() == null) e.rejectValue("passwordSpecialCharRequired", "required", "Required");
        if (d.getPasswordSpacesAllowed() == null) e.rejectValue("passwordSpacesAllowed", "required", "Required");
        if (d.getPasswordExpiryEnabled() == null) e.rejectValue("passwordExpiryEnabled", "required", "Required");
        range(e, "passwordExpiryDays", d.getPasswordExpiryDays(), 30, 365);
        range(e, "passwordFirstReminderDays", d.getPasswordFirstReminderDays(), 1, 90);
        range(e, "passwordSecondReminderDays", d.getPasswordSecondReminderDays(), 1, 30);
        range(e, "passwordHistoryCount", d.getPasswordHistoryCount(), 1, 24);
        if (d.getCompromisedPasswordCheckEnabled() == null) e.rejectValue("compromisedPasswordCheckEnabled", "required", "Required");
        range(e, "otpLength", d.getOtpLength(), 6, 8);
        range(e, "otpExpiryMinutes", d.getOtpExpiryMinutes(), 1, 10);
        range(e, "otpMaxAttempts", d.getOtpMaxAttempts(), 3, 10);
        range(e, "otpResendIntervalSeconds", d.getOtpResendIntervalSeconds(), 30, 300);
        range(e, "otpMaxRequestsPerUserHour", d.getOtpMaxRequestsPerUserHour(), 1, 20);
        if (d.getPasswordRecoveryEnabled() == null) e.rejectValue("passwordRecoveryEnabled", "required", "Required");
        range(e, "recoveryOtpLength", d.getRecoveryOtpLength(), 6, 8);
        range(e, "recoveryOtpExpiryMinutes", d.getRecoveryOtpExpiryMinutes(), 1, 10);
        range(e, "recoveryOtpMaxAttempts", d.getRecoveryOtpMaxAttempts(), 3, 10);
        range(e, "recoveryOtpResendSeconds", d.getRecoveryOtpResendSeconds(), 30, 300);
        range(e, "passwordResetTokenExpiryMinutes", d.getPasswordResetTokenExpiryMinutes(), 1, 15);
        if (d.getEmailVerificationEnabled() == null) e.rejectValue("emailVerificationEnabled", "required", "Required");
        if (d.getEmailChangeEnabled() == null) e.rejectValue("emailChangeEnabled", "required", "Required");
        range(e, "emailVerificationOtpLength", d.getEmailVerificationOtpLength(), 6, 8);
        range(e, "emailVerificationOtpExpiryMinutes", d.getEmailVerificationOtpExpiryMinutes(), 1, 10);
        range(e, "emailVerificationOtpMaxAttempts", d.getEmailVerificationOtpMaxAttempts(), 3, 10);
        range(e, "emailVerificationResendSeconds", d.getEmailVerificationResendSeconds(), 30, 300);
        range(e, "emailVerificationMaxRequestsHour", d.getEmailVerificationMaxRequestsHour(), 1, 20);
        range(e, "passwordLoginIpMaxRequests", d.getPasswordLoginIpMaxRequests(), 1, 1000);
        range(e, "passwordLoginIpWindowSeconds", d.getPasswordLoginIpWindowSeconds(), 10, 86400);
        range(e, "passwordLoginIdentifierMaxRequests", d.getPasswordLoginIdentifierMaxRequests(), 1, 1000);
        range(e, "passwordLoginIdentifierWindowSeconds", d.getPasswordLoginIdentifierWindowSeconds(), 10, 86400);
        range(e, "otpIpSendMaxRequests", d.getOtpIpSendMaxRequests(), 1, 1000);
        range(e, "otpIpSendWindowSeconds", d.getOtpIpSendWindowSeconds(), 10, 86400);
        range(e, "otpIpVerifyMaxRequests", d.getOtpIpVerifyMaxRequests(), 1, 1000);
        range(e, "otpIpVerifyWindowSeconds", d.getOtpIpVerifyWindowSeconds(), 10, 86400);
        range(e, "otpDestinationMaxRequests", d.getOtpDestinationMaxRequests(), 1, 1000);
        range(e, "otpDestinationWindowSeconds", d.getOtpDestinationWindowSeconds(), 10, 86400);
        range(e, "recoveryIpSendMaxRequests", d.getRecoveryIpSendMaxRequests(), 1, 1000);
        range(e, "recoveryIpSendWindowSeconds", d.getRecoveryIpSendWindowSeconds(), 10, 86400);
        range(e, "recoveryEmailMaxRequests", d.getRecoveryEmailMaxRequests(), 1, 1000);
        range(e, "recoveryEmailWindowSeconds", d.getRecoveryEmailWindowSeconds(), 10, 86400);
        range(e, "recoveryIpVerifyMaxRequests", d.getRecoveryIpVerifyMaxRequests(), 1, 1000);
        range(e, "recoveryIpVerifyWindowSeconds", d.getRecoveryIpVerifyWindowSeconds(), 10, 86400);
        range(e, "passwordResetIpMaxRequests", d.getPasswordResetIpMaxRequests(), 1, 1000);
        range(e, "passwordResetIpWindowSeconds", d.getPasswordResetIpWindowSeconds(), 10, 86400);
        range(e, "passwordChangeIpMaxRequests", d.getPasswordChangeIpMaxRequests(), 1, 1000);
        range(e, "passwordChangeIpWindowSeconds", d.getPasswordChangeIpWindowSeconds(), 10, 86400);
        range(e, "passwordChangeUserMaxRequests", d.getPasswordChangeUserMaxRequests(), 1, 1000);
        range(e, "passwordChangeUserWindowSeconds", d.getPasswordChangeUserWindowSeconds(), 10, 86400);
        if (d.getCaptchaEnabled() == null) e.rejectValue("captchaEnabled", "required", "Required");
        range(e, "captchaFreeAttempts", d.getCaptchaFreeAttempts(), 1, 10);
        range(e, "captchaWindowSeconds", d.getCaptchaWindowSeconds(), 60, 86400);
        range(e, "sessionIdleTimeoutMinutes", d.getSessionIdleTimeoutMinutes(), 5, 120);
        range(e, "sessionWarningMinutes", d.getSessionWarningMinutes(), 1, 10);
        range(e, "sessionMaxDurationHours", d.getSessionMaxDurationHours(), 1, 24);
        if (d.getMultipleSessionsAllowed() == null) e.rejectValue("multipleSessionsAllowed", "required", "Required");
        range(e, "maxActiveSessions", d.getMaxActiveSessions(), 1, 10);
        if (d.getReplaceOldestSessionAllowed() == null) e.rejectValue("replaceOldestSessionAllowed", "required", "Required");
        range(e, "jwtAccessTokenExpiryMinutes", d.getJwtAccessTokenExpiryMinutes(), 5, 60);
        range(e, "refreshTokenExpiryHours", d.getRefreshTokenExpiryHours(), 1, 24);
        range(e, "refreshTokenRetentionDays", d.getRefreshTokenRetentionDays(), 30, 365);
        if (d.getLoginNotificationDefaultEnabled() == null) e.rejectValue("loginNotificationDefaultEnabled", "required", "Required");
        range(e, "securityAlertCooldownMinutes", d.getSecurityAlertCooldownMinutes(), 5, 1440);
        if (d.getTrustedDevicesEnabled() == null) e.rejectValue("trustedDevicesEnabled", "required", "Required");
        range(e, "trustedDeviceValidityDays", d.getTrustedDeviceValidityDays(), 1, 90);
        range(e, "maxTrustedDevicesPerUser", d.getMaxTrustedDevicesPerUser(), 1, 10);
        if (d.getMfaEnabled() == null) e.rejectValue("mfaEnabled", "required", "Required");
        if (d.getMfaRequiredSuperAdmin() == null) e.rejectValue("mfaRequiredSuperAdmin", "required", "Required");
        if (d.getMfaRequiredAdmin() == null) e.rejectValue("mfaRequiredAdmin", "required", "Required");
        range(e, "mfaChallengeExpiryMinutes", d.getMfaChallengeExpiryMinutes(), 1, 10);
        range(e, "mfaMaxAttempts", d.getMfaMaxAttempts(), 3, 10);
        range(e, "mfaRecoveryCodeCount", d.getMfaRecoveryCodeCount(), 5, 10);
        if (d.getIpAccessEnabled() == null) e.rejectValue("ipAccessEnabled", "required", "Required");
        range(e, "reauthValidityMinutes", d.getReauthValidityMinutes(), 1, 10);
        range(e, "reauthMaxAttempts", d.getReauthMaxAttempts(), 3, 10);
        range(e, "reauthLockDurationMinutes", d.getReauthLockDurationMinutes(), 5, 60);
        if (Boolean.TRUE.equals(d.getMaintenanceEnabled()) && Boolean.TRUE.equals(d.getMaintenanceBlockNewLogins())) {
            if (d.getMaintenanceStartAt()==null || d.getMaintenanceEndAt()==null ||
                d.getMaintenanceEndAt().isAfter(d.getMaintenanceStartAt().plusHours(1)))
                e.rejectValue("maintenanceEndAt","bounded","A UTC maintenance window of at most one hour is required");
            if (!Boolean.TRUE.equals(d.getMaintenancePreserveSessions()))
                e.rejectValue("maintenancePreserveSessions","required","Existing sessions must be preserved");
        }
        if (d.getMaintenanceEnabled() == null) e.rejectValue("maintenanceEnabled", "required", "Required");
        if (d.getMaintenanceBlockNewLogins() == null) e.rejectValue("maintenanceBlockNewLogins", "required", "Required");
        if (d.getMaintenancePreserveSessions() == null) e.rejectValue("maintenancePreserveSessions", "required", "Required");
        range(e, "otpRetentionDays", d.getOtpRetentionDays(), 7, 365);
        range(e, "sessionAuditRetentionDays", d.getSessionAuditRetentionDays(), 30, 365);
        range(e, "mfaChallengeRetentionDays", d.getMfaChallengeRetentionDays(), 7, 365);
        if (d.getExpectedVersion() == null || d.getExpectedVersion() < 0) e.rejectValue("expectedVersion", "version.invalid", "Nonnegative version required");
        reason(e, d.getChangeReason());
        if (!Boolean.TRUE.equals(d.getPasswordLoginEnabled()) && !Boolean.TRUE.equals(d.getEmailOtpLoginEnabled())) e.reject("login.required", "At least one supported login method required");
        if (!"BLOCK_LIST".equals(d.getIpAccessMode()) && !"ALLOW_LIST".equals(d.getIpAccessMode())) e.rejectValue("ipAccessMode", "invalid", "Invalid IP access mode");
        if (d.getMaintenanceMessage() != null && d.getMaintenanceMessage().length() > 500) e.rejectValue("maintenanceMessage", "length", "Maximum 500 characters");
        if (d.getMaintenanceStartAt() != null && d.getMaintenanceEndAt() != null && !d.getMaintenanceEndAt().isAfter(d.getMaintenanceStartAt())) e.rejectValue("maintenanceEndAt", "order", "End must follow start");
        if (Boolean.FALSE.equals(d.getMultipleSessionsAllowed()) && !Integer.valueOf(1).equals(d.getMaxActiveSessions())) e.rejectValue("maxActiveSessions", "session.limit", "Single session requires limit 1");
        if (Boolean.FALSE.equals(d.getMfaEnabled()) && (Boolean.TRUE.equals(d.getMfaRequiredAdmin()) || Boolean.TRUE.equals(d.getMfaRequiredSuperAdmin()))) e.reject("mfa.disabled", "Mandatory MFA requires MFA enabled");
        order(e, "passwordMinLength", d.getPasswordMinLength(), d.getPasswordMaxLength(), 1, false);
        order(e, "passwordFirstReminderDays", d.getPasswordFirstReminderDays(), d.getPasswordExpiryDays(), 1, true);
        order(e, "passwordSecondReminderDays", d.getPasswordSecondReminderDays(), d.getPasswordFirstReminderDays(), 1, true);
        order(e, "otpResendIntervalSeconds", d.getOtpResendIntervalSeconds(), d.getOtpExpiryMinutes(), 60, true);
        order(e, "recoveryOtpResendSeconds", d.getRecoveryOtpResendSeconds(), d.getRecoveryOtpExpiryMinutes(), 60, true);
        order(e, "emailVerificationResendSeconds", d.getEmailVerificationResendSeconds(), d.getEmailVerificationOtpExpiryMinutes(), 60, true);
        order(e, "sessionWarningMinutes", d.getSessionWarningMinutes(), d.getSessionIdleTimeoutMinutes(), 1, true);
        order(e, "sessionIdleTimeoutMinutes", d.getSessionIdleTimeoutMinutes(), d.getSessionMaxDurationHours(), 60, false);
        order(e, "jwtAccessTokenExpiryMinutes", d.getJwtAccessTokenExpiryMinutes(), d.getSessionMaxDurationHours(), 60, false);
        order(e, "refreshTokenExpiryHours", d.getRefreshTokenExpiryHours(), d.getSessionMaxDurationHours(), 1, false);
    }
    private static void range(Errors e, String field, Integer value, int min, int max) {
        if (value == null || value < min || value > max) e.rejectValue(field, "range", "Required range: " + min + " to " + max);
    }
    private static void order(Errors e, String field, Integer a, Integer b, int multiplier, boolean strict) {
        if (a != null && b != null && (strict ? a >= (long)b * multiplier : a > (long)b * multiplier)) e.rejectValue(field, "policy.order", "Conflicting policy values");
    }
    static void reason(Errors e, String value) {
        if (value == null || value.isBlank() || value.length() > 500) e.rejectValue("changeReason", "reason.invalid", "Reason required, maximum 500 characters");
    }
}
