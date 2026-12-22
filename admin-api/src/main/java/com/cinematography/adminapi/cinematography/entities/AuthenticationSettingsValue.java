package com.cinematography.adminapi.cinematography.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "authentication_settings", schema = "dbo")
public class AuthenticationSettingsValue {
    @Id
    @Column(name = "settings_id", nullable = false, columnDefinition = "bigint")
    private Long settingsId;

    @Version
    @Column(name = "settings_version", nullable = false, columnDefinition = "bigint")
    private Long settingsVersion;

    @Column(name = "password_login_enabled", nullable = false, columnDefinition = "bit")
    private Boolean passwordLoginEnabled;

    @Column(name = "email_otp_login_enabled", nullable = false, columnDefinition = "bit")
    private Boolean emailOtpLoginEnabled;

    @Column(name = "mobile_otp_login_enabled", nullable = false, columnDefinition = "bit")
    private Boolean mobileOtpLoginEnabled;

    @Column(name = "max_failed_login_attempts", nullable = false, columnDefinition = "int")
    private Integer maxFailedLoginAttempts;

    @Column(name = "account_lock_duration_minutes", nullable = false, columnDefinition = "int")
    private Integer accountLockDurationMinutes;

    @Column(name = "password_min_length", nullable = false, columnDefinition = "int")
    private Integer passwordMinLength;

    @Column(name = "password_max_length", nullable = false, columnDefinition = "int")
    private Integer passwordMaxLength;

    @Column(name = "password_uppercase_required", nullable = false, columnDefinition = "bit")
    private Boolean passwordUppercaseRequired;

    @Column(name = "password_lowercase_required", nullable = false, columnDefinition = "bit")
    private Boolean passwordLowercaseRequired;

    @Column(name = "password_numeric_required", nullable = false, columnDefinition = "bit")
    private Boolean passwordNumericRequired;

    @Column(name = "password_special_char_required", nullable = false, columnDefinition = "bit")
    private Boolean passwordSpecialCharRequired;

    @Column(name = "password_spaces_allowed", nullable = false, columnDefinition = "bit")
    private Boolean passwordSpacesAllowed;

    @Column(name = "password_expiry_enabled", nullable = false, columnDefinition = "bit")
    private Boolean passwordExpiryEnabled;

    @Column(name = "password_expiry_days", nullable = false, columnDefinition = "int")
    private Integer passwordExpiryDays;

    @Column(name = "password_first_reminder_days", nullable = false, columnDefinition = "int")
    private Integer passwordFirstReminderDays;

    @Column(name = "password_second_reminder_days", nullable = false, columnDefinition = "int")
    private Integer passwordSecondReminderDays;

    @Column(name = "password_history_count", nullable = false, columnDefinition = "int")
    private Integer passwordHistoryCount;

    @Column(name = "compromised_password_check_enabled", nullable = false, columnDefinition = "bit")
    private Boolean compromisedPasswordCheckEnabled;

    @Column(name = "otp_length", nullable = false, columnDefinition = "int")
    private Integer otpLength;

    @Column(name = "otp_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer otpExpiryMinutes;

    @Column(name = "otp_max_attempts", nullable = false, columnDefinition = "int")
    private Integer otpMaxAttempts;

    @Column(name = "otp_resend_interval_seconds", nullable = false, columnDefinition = "int")
    private Integer otpResendIntervalSeconds;

    @Column(name = "otp_max_requests_per_user_hour", nullable = false, columnDefinition = "int")
    private Integer otpMaxRequestsPerUserHour;

    @Column(name = "password_recovery_enabled", nullable = false, columnDefinition = "bit")
    private Boolean passwordRecoveryEnabled;

    @Column(name = "recovery_otp_length", nullable = false, columnDefinition = "int")
    private Integer recoveryOtpLength;

    @Column(name = "recovery_otp_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer recoveryOtpExpiryMinutes;

    @Column(name = "recovery_otp_max_attempts", nullable = false, columnDefinition = "int")
    private Integer recoveryOtpMaxAttempts;

    @Column(name = "recovery_otp_resend_seconds", nullable = false, columnDefinition = "int")
    private Integer recoveryOtpResendSeconds;

    @Column(name = "password_reset_token_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer passwordResetTokenExpiryMinutes;

    @Column(name = "email_verification_enabled", nullable = false, columnDefinition = "bit")
    private Boolean emailVerificationEnabled;

    @Column(name = "email_change_enabled", nullable = false, columnDefinition = "bit")
    private Boolean emailChangeEnabled;

    @Column(name = "email_verification_otp_length", nullable = false, columnDefinition = "int")
    private Integer emailVerificationOtpLength;

    @Column(name = "email_verification_otp_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer emailVerificationOtpExpiryMinutes;

    @Column(name = "email_verification_otp_max_attempts", nullable = false, columnDefinition = "int")
    private Integer emailVerificationOtpMaxAttempts;

    @Column(name = "email_verification_resend_seconds", nullable = false, columnDefinition = "int")
    private Integer emailVerificationResendSeconds;

    @Column(name = "email_verification_max_requests_hour", nullable = false, columnDefinition = "int")
    private Integer emailVerificationMaxRequestsHour;

    @Column(name = "password_login_ip_max_requests", nullable = false, columnDefinition = "int")
    private Integer passwordLoginIpMaxRequests;

    @Column(name = "password_login_ip_window_seconds", nullable = false, columnDefinition = "int")
    private Integer passwordLoginIpWindowSeconds;

    @Column(name = "password_login_identifier_max_requests", nullable = false, columnDefinition = "int")
    private Integer passwordLoginIdentifierMaxRequests;

    @Column(name = "password_login_identifier_window_seconds", nullable = false, columnDefinition = "int")
    private Integer passwordLoginIdentifierWindowSeconds;

    @Column(name = "otp_ip_send_max_requests", nullable = false, columnDefinition = "int")
    private Integer otpIpSendMaxRequests;

    @Column(name = "otp_ip_send_window_seconds", nullable = false, columnDefinition = "int")
    private Integer otpIpSendWindowSeconds;

    @Column(name = "otp_ip_verify_max_requests", nullable = false, columnDefinition = "int")
    private Integer otpIpVerifyMaxRequests;

    @Column(name = "otp_ip_verify_window_seconds", nullable = false, columnDefinition = "int")
    private Integer otpIpVerifyWindowSeconds;

    @Column(name = "otp_destination_max_requests", nullable = false, columnDefinition = "int")
    private Integer otpDestinationMaxRequests;

    @Column(name = "otp_destination_window_seconds", nullable = false, columnDefinition = "int")
    private Integer otpDestinationWindowSeconds;

    @Column(name = "recovery_ip_send_max_requests", nullable = false, columnDefinition = "int")
    private Integer recoveryIpSendMaxRequests;

    @Column(name = "recovery_ip_send_window_seconds", nullable = false, columnDefinition = "int")
    private Integer recoveryIpSendWindowSeconds;

    @Column(name = "recovery_email_max_requests", nullable = false, columnDefinition = "int")
    private Integer recoveryEmailMaxRequests;

    @Column(name = "recovery_email_window_seconds", nullable = false, columnDefinition = "int")
    private Integer recoveryEmailWindowSeconds;

    @Column(name = "recovery_ip_verify_max_requests", nullable = false, columnDefinition = "int")
    private Integer recoveryIpVerifyMaxRequests;

    @Column(name = "recovery_ip_verify_window_seconds", nullable = false, columnDefinition = "int")
    private Integer recoveryIpVerifyWindowSeconds;

    @Column(name = "password_reset_ip_max_requests", nullable = false, columnDefinition = "int")
    private Integer passwordResetIpMaxRequests;

    @Column(name = "password_reset_ip_window_seconds", nullable = false, columnDefinition = "int")
    private Integer passwordResetIpWindowSeconds;

    @Column(name = "password_change_ip_max_requests", nullable = false, columnDefinition = "int")
    private Integer passwordChangeIpMaxRequests;

    @Column(name = "password_change_ip_window_seconds", nullable = false, columnDefinition = "int")
    private Integer passwordChangeIpWindowSeconds;

    @Column(name = "password_change_user_max_requests", nullable = false, columnDefinition = "int")
    private Integer passwordChangeUserMaxRequests;

    @Column(name = "password_change_user_window_seconds", nullable = false, columnDefinition = "int")
    private Integer passwordChangeUserWindowSeconds;

    @Column(name = "captcha_enabled", nullable = false, columnDefinition = "bit")
    private Boolean captchaEnabled;

    @Column(name = "captcha_free_attempts", nullable = false, columnDefinition = "int")
    private Integer captchaFreeAttempts;

    @Column(name = "captcha_window_seconds", nullable = false, columnDefinition = "int")
    private Integer captchaWindowSeconds;

    @Column(name = "session_idle_timeout_minutes", nullable = false, columnDefinition = "int")
    private Integer sessionIdleTimeoutMinutes;

    @Column(name = "session_warning_minutes", nullable = false, columnDefinition = "int")
    private Integer sessionWarningMinutes;

    @Column(name = "session_max_duration_hours", nullable = false, columnDefinition = "int")
    private Integer sessionMaxDurationHours;

    @Column(name = "multiple_sessions_allowed", nullable = false, columnDefinition = "bit")
    private Boolean multipleSessionsAllowed;

    @Column(name = "max_active_sessions", nullable = false, columnDefinition = "int")
    private Integer maxActiveSessions;

    @Column(name = "replace_oldest_session_allowed", nullable = false, columnDefinition = "bit")
    private Boolean replaceOldestSessionAllowed;

    @Column(name = "jwt_access_token_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer jwtAccessTokenExpiryMinutes;

    @Column(name = "refresh_token_expiry_hours", nullable = false, columnDefinition = "int")
    private Integer refreshTokenExpiryHours;

    @Column(name = "refresh_token_retention_days", nullable = false, columnDefinition = "int")
    private Integer refreshTokenRetentionDays;

    @Column(name = "login_notification_default_enabled", nullable = false, columnDefinition = "bit")
    private Boolean loginNotificationDefaultEnabled;

    @Column(name = "security_alert_cooldown_minutes", nullable = false, columnDefinition = "int")
    private Integer securityAlertCooldownMinutes;

    @Column(name = "trusted_devices_enabled", nullable = false, columnDefinition = "bit")
    private Boolean trustedDevicesEnabled;

    @Column(name = "trusted_device_validity_days", nullable = false, columnDefinition = "int")
    private Integer trustedDeviceValidityDays;

    @Column(name = "max_trusted_devices_per_user", nullable = false, columnDefinition = "int")
    private Integer maxTrustedDevicesPerUser;

    @Column(name = "mfa_enabled", nullable = false, columnDefinition = "bit")
    private Boolean mfaEnabled;

    @Column(name = "mfa_required_super_admin", nullable = false, columnDefinition = "bit")
    private Boolean mfaRequiredSuperAdmin;

    @Column(name = "mfa_required_admin", nullable = false, columnDefinition = "bit")
    private Boolean mfaRequiredAdmin;

    @Column(name = "mfa_challenge_expiry_minutes", nullable = false, columnDefinition = "int")
    private Integer mfaChallengeExpiryMinutes;

    @Column(name = "mfa_max_attempts", nullable = false, columnDefinition = "int")
    private Integer mfaMaxAttempts;

    @Column(name = "mfa_recovery_code_count", nullable = false, columnDefinition = "int")
    private Integer mfaRecoveryCodeCount;

    @Column(name = "ip_access_enabled", nullable = false, columnDefinition = "bit")
    private Boolean ipAccessEnabled;

    @Column(name = "ip_access_mode", nullable = false, columnDefinition = "varchar(20)")
    private String ipAccessMode;

    @Column(name = "reauth_validity_minutes", nullable = false, columnDefinition = "int")
    private Integer reauthValidityMinutes;

    @Column(name = "reauth_max_attempts", nullable = false, columnDefinition = "int")
    private Integer reauthMaxAttempts;

    @Column(name = "reauth_lock_duration_minutes", nullable = false, columnDefinition = "int")
    private Integer reauthLockDurationMinutes;

    @Column(name = "maintenance_enabled", nullable = false, columnDefinition = "bit")
    private Boolean maintenanceEnabled;

    @Column(name = "maintenance_block_new_logins", nullable = false, columnDefinition = "bit")
    private Boolean maintenanceBlockNewLogins;

    @Column(name = "maintenance_preserve_sessions", nullable = false, columnDefinition = "bit")
    private Boolean maintenancePreserveSessions;

    @Column(name = "maintenance_start_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime maintenanceStartAt;

    @Column(name = "maintenance_end_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime maintenanceEndAt;

    @Column(name = "maintenance_message", nullable = true, columnDefinition = "nvarchar(500)")
    private String maintenanceMessage;

    @Column(name = "otp_retention_days", nullable = false, columnDefinition = "int")
    private Integer otpRetentionDays;

    @Column(name = "session_audit_retention_days", nullable = false, columnDefinition = "int")
    private Integer sessionAuditRetentionDays;

    @Column(name = "mfa_challenge_retention_days", nullable = false, columnDefinition = "int")
    private Integer mfaChallengeRetentionDays;

    @Column(name = "created_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime createdAt;

    @Column(name = "created_by", nullable = false, columnDefinition = "varchar(50)")
    private String createdBy;

    @Column(name = "modified_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime modifiedAt;

    @Column(name = "modified_by", nullable = false, columnDefinition = "varchar(50)")
    private String modifiedBy;

    @Column(name = "change_reason", nullable = false, columnDefinition = "nvarchar(500)")
    private String changeReason;

}
