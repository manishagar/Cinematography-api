
USE [CinematographyDB];
GO

SET XACT_ABORT ON;
GO

IF OBJECT_ID(
    N'authentication_settings',
    N'U'
) IS NULL
BEGIN

    CREATE TABLE [authentication_settings]
    (
        --------------------------------------------------
        -- 1. Configuration identification
        --------------------------------------------------

        [settings_id] [bigint] NOT NULL,
        [settings_version] [bigint] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 2. Login policy
        --------------------------------------------------

        [password_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_otp_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [mobile_otp_login_enabled] [bit] NOT NULL
            DEFAULT (0),

        [max_failed_login_attempts] [int] NOT NULL
            DEFAULT (5),

        [account_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 3. Password policy
        --------------------------------------------------

        [password_min_length] [int] NOT NULL
            DEFAULT (15),

        [password_max_length] [int] NOT NULL
            DEFAULT (128),

        [password_uppercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_lowercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_numeric_required] [bit] NOT NULL
            DEFAULT (0),

        [password_special_char_required] [bit] NOT NULL
            DEFAULT (0),

        [password_spaces_allowed] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_enabled] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_days] [int] NOT NULL
            DEFAULT (90),

        [password_first_reminder_days] [int] NOT NULL
            DEFAULT (15),

        [password_second_reminder_days] [int] NOT NULL
            DEFAULT (7),

        [password_history_count] [int] NOT NULL
            DEFAULT (5),

        [compromised_password_check_enabled] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 4. Login OTP policy
        --------------------------------------------------

        [otp_length] [int] NOT NULL
            DEFAULT (6),

        [otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [otp_resend_interval_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_max_requests_per_user_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 5. Password recovery policy
        --------------------------------------------------

        [password_recovery_enabled] [bit] NOT NULL
            DEFAULT (1),

        [recovery_otp_length] [int] NOT NULL
            DEFAULT (6),

        [recovery_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [password_reset_token_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 6. Email verification policy
        --------------------------------------------------

        [email_verification_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_change_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_verification_otp_length] [int] NOT NULL
            DEFAULT (6),

        [email_verification_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [email_verification_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [email_verification_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [email_verification_max_requests_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 7. Password login rate limiting
        --------------------------------------------------

        [password_login_ip_max_requests] [int] NOT NULL
            DEFAULT (60),

        [password_login_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_login_identifier_max_requests] [int] NOT NULL
            DEFAULT (15),

        [password_login_identifier_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 8. OTP rate limiting
        --------------------------------------------------

        [otp_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [otp_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [otp_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [otp_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_destination_max_requests] [int] NOT NULL
            DEFAULT (5),

        [otp_destination_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        --------------------------------------------------
        -- 9. Password recovery rate limiting
        --------------------------------------------------

        [recovery_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [recovery_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_email_max_requests] [int] NOT NULL
            DEFAULT (5),

        [recovery_email_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [recovery_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_reset_ip_max_requests] [int] NOT NULL
            DEFAULT (20),

        [password_reset_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 10. Password change rate limiting
        --------------------------------------------------

        [password_change_ip_max_requests] [int] NOT NULL
            DEFAULT (30),

        [password_change_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_change_user_max_requests] [int] NOT NULL
            DEFAULT (5),

        [password_change_user_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 11. CAPTCHA policy
        --------------------------------------------------

        [captcha_enabled] [bit] NOT NULL
            DEFAULT (0),

        [captcha_free_attempts] [int] NOT NULL
            DEFAULT (3),

        [captcha_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 12. Session policy
        --------------------------------------------------

        [session_idle_timeout_minutes] [int] NOT NULL
            DEFAULT (15),

        [session_warning_minutes] [int] NOT NULL
            DEFAULT (2),

        [session_max_duration_hours] [int] NOT NULL
            DEFAULT (8),

        [multiple_sessions_allowed] [bit] NOT NULL
            DEFAULT (1),

        [max_active_sessions] [int] NOT NULL
            DEFAULT (3),

        [replace_oldest_session_allowed] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 13. JWT and refresh token policy
        --------------------------------------------------

        [jwt_access_token_expiry_minutes] [int] NOT NULL
            DEFAULT (60),

        [refresh_token_expiry_hours] [int] NOT NULL
            DEFAULT (8),

        [refresh_token_retention_days] [int] NOT NULL
            DEFAULT (90),

        --------------------------------------------------
        -- 14. Account security policy
        --------------------------------------------------

        [login_notification_default_enabled] [bit] NOT NULL
            DEFAULT (1),

        [security_alert_cooldown_minutes] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 15. Trusted device policy
        --------------------------------------------------

        [trusted_devices_enabled] [bit] NOT NULL
            DEFAULT (0),

        [trusted_device_validity_days] [int] NOT NULL
            DEFAULT (30),

        [max_trusted_devices_per_user] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 16. MFA policy
        --------------------------------------------------

        [mfa_enabled] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_super_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_challenge_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [mfa_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [mfa_recovery_code_count] [int] NOT NULL
            DEFAULT (10),

        --------------------------------------------------
        -- 17. IP access policy
        --------------------------------------------------

        [ip_access_enabled] [bit] NOT NULL
            DEFAULT (0),

        [ip_access_mode] [varchar](20) NOT NULL
            DEFAULT ('BLOCK_LIST'),

        --------------------------------------------------
        -- 18. Reauthentication policy
        --------------------------------------------------

        [reauth_validity_minutes] [int] NOT NULL
            DEFAULT (5),

        [reauth_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [reauth_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 19. Authentication maintenance policy
        --------------------------------------------------

        [maintenance_enabled] [bit] NOT NULL
            DEFAULT (0),

        [maintenance_block_new_logins] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_preserve_sessions] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_start_at] [datetime2](6) NULL,

        [maintenance_end_at] [datetime2](6) NULL,

        [maintenance_message] [nvarchar](500) NULL,

        --------------------------------------------------
        -- 20. Cleanup and retention policy
        --------------------------------------------------

        [otp_retention_days] [int] NOT NULL
            DEFAULT (30),

        [session_audit_retention_days] [int] NOT NULL
            DEFAULT (90),

        [mfa_challenge_retention_days] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 21. Audit information
        --------------------------------------------------

        [created_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,

        [modified_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [modified_by] [varchar](50) NOT NULL,

        [change_reason] [nvarchar](500) NOT NULL,

        --------------------------------------------------
        -- Primary key and singleton constraint
        --------------------------------------------------

        CONSTRAINT [PK_authentication_settings]
            PRIMARY KEY CLUSTERED ([settings_id]),

        CONSTRAINT [CK_auth_settings_singleton]
            CHECK ([settings_id] = 1),

        CONSTRAINT [CK_auth_settings_version]
            CHECK ([settings_version] >= 0),

        --------------------------------------------------
        -- Login constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_login_methods]
            CHECK (
                [password_login_enabled] = 1
                OR [email_otp_login_enabled] = 1
            ),

        CONSTRAINT [CK_auth_settings_login_attempts]
            CHECK (
                [max_failed_login_attempts]
                    BETWEEN 3 AND 10
            ),

        CONSTRAINT [CK_auth_settings_lock_duration]
            CHECK (
                [account_lock_duration_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Password constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_password_length]
            CHECK (
                [password_min_length] BETWEEN 15 AND 64
                AND [password_max_length] BETWEEN 64 AND 256
                AND [password_min_length] <= [password_max_length]
            ),

        CONSTRAINT [CK_auth_settings_password_expiry]
            CHECK (
                [password_expiry_days] BETWEEN 30 AND 365
                AND [password_first_reminder_days]
                    BETWEEN 1 AND 90
                AND [password_second_reminder_days]
                    BETWEEN 1 AND 30
                AND [password_first_reminder_days]
                    < [password_expiry_days]
                AND [password_second_reminder_days]
                    < [password_first_reminder_days]
            ),

        CONSTRAINT [CK_auth_settings_password_history]
            CHECK (
                [password_history_count] BETWEEN 1 AND 24
            ),

        --------------------------------------------------
        -- OTP constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_otp_policy]
            CHECK (
                [otp_length] BETWEEN 6 AND 8
                AND [otp_expiry_minutes] BETWEEN 1 AND 10
                AND [otp_max_attempts] BETWEEN 3 AND 10
                AND [otp_resend_interval_seconds]
                    BETWEEN 30 AND 300
                AND [otp_resend_interval_seconds]
                    < ([otp_expiry_minutes] * 60)
                AND [otp_max_requests_per_user_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Password recovery constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_recovery_policy]
            CHECK (
                [recovery_otp_length] BETWEEN 6 AND 8
                AND [recovery_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [recovery_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [recovery_otp_resend_seconds]
                    BETWEEN 30 AND 300
                AND [recovery_otp_resend_seconds]
                    < ([recovery_otp_expiry_minutes] * 60)
                AND [password_reset_token_expiry_minutes]
                    BETWEEN 1 AND 15
            ),

        --------------------------------------------------
        -- Email verification constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_email_policy]
            CHECK (
                [email_verification_otp_length]
                    BETWEEN 6 AND 8
                AND [email_verification_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [email_verification_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [email_verification_resend_seconds]
                    BETWEEN 30 AND 300
                AND [email_verification_resend_seconds]
                    < ([email_verification_otp_expiry_minutes] * 60)
                AND [email_verification_max_requests_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Rate limit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_rate_requests]
            CHECK (
                [password_login_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_login_identifier_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_destination_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_email_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_reset_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_user_max_requests]
                    BETWEEN 1 AND 1000
            ),

        CONSTRAINT [CK_auth_settings_rate_windows]
            CHECK (
                [password_login_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_login_identifier_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_destination_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_email_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_reset_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_user_window_seconds]
                    BETWEEN 10 AND 86400
            ),

        --------------------------------------------------
        -- CAPTCHA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_captcha]
            CHECK (
                [captcha_free_attempts] BETWEEN 1 AND 10
                AND [captcha_window_seconds]
                    BETWEEN 60 AND 86400
            ),

        --------------------------------------------------
        -- Session constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_session_timeout]
            CHECK (
                [session_idle_timeout_minutes]
                    BETWEEN 5 AND 120
                AND [session_warning_minutes]
                    BETWEEN 1 AND 10
                AND [session_max_duration_hours]
                    BETWEEN 1 AND 24
                AND [session_warning_minutes]
                    < [session_idle_timeout_minutes]
                AND [session_idle_timeout_minutes]
                    <= ([session_max_duration_hours] * 60)
            ),

        CONSTRAINT [CK_auth_settings_session_limit]
            CHECK (
                [max_active_sessions] BETWEEN 1 AND 10
                AND (
                    [multiple_sessions_allowed] = 1
                    OR [max_active_sessions] = 1
                )
            ),

        --------------------------------------------------
        -- JWT constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_jwt_policy]
            CHECK (
                [jwt_access_token_expiry_minutes]
                    BETWEEN 5 AND 60
                AND [refresh_token_expiry_hours]
                    BETWEEN 1 AND 24
                AND [jwt_access_token_expiry_minutes]
                    <= ([session_max_duration_hours] * 60)
                AND [refresh_token_expiry_hours]
                    <= [session_max_duration_hours]
                AND [refresh_token_retention_days]
                    BETWEEN 30 AND 365
            ),

        --------------------------------------------------
        -- Account security constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_alert_cooldown]
            CHECK (
                [security_alert_cooldown_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Trusted device constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_trusted_devices]
            CHECK (
                [trusted_device_validity_days]
                    BETWEEN 1 AND 90
                AND [max_trusted_devices_per_user]
                    BETWEEN 1 AND 10
            ),

        --------------------------------------------------
        -- MFA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_mfa_policy]
            CHECK (
                [mfa_challenge_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [mfa_max_attempts]
                    BETWEEN 3 AND 10
                AND [mfa_recovery_code_count]
                    BETWEEN 5 AND 10
                AND (
                    [mfa_enabled] = 1
                    OR (
                        [mfa_required_super_admin] = 0
                        AND [mfa_required_admin] = 0
                    )
                )
            ),

        --------------------------------------------------
        -- IP access constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_ip_mode]
            CHECK (
                [ip_access_mode] IN (
                    'BLOCK_LIST',
                    'ALLOW_LIST'
                )
            ),

        --------------------------------------------------
        -- Reauthentication constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_reauth_policy]
            CHECK (
                [reauth_validity_minutes]
                    BETWEEN 1 AND 10
                AND [reauth_max_attempts]
                    BETWEEN 3 AND 10
                AND [reauth_lock_duration_minutes]
                    BETWEEN 5 AND 60
            ),

        --------------------------------------------------
        -- Maintenance constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_maintenance_dates]
            CHECK (
                [maintenance_start_at] IS NULL
                OR [maintenance_end_at] IS NULL
                OR [maintenance_end_at] > [maintenance_start_at]
            ),

        --------------------------------------------------
        -- Retention constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_retention]
            CHECK (
                [otp_retention_days] BETWEEN 7 AND 365
                AND [session_audit_retention_days]
                    BETWEEN 30 AND 365
                AND [mfa_challenge_retention_days]
                    BETWEEN 7 AND 365
            ),

        --------------------------------------------------
        -- Audit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_change_reason]
            CHECK (
                LEN(LTRIM(RTRIM([change_reason]))) > 0
            )
    );

    PRINT 'authentication_settings table created successfully.';

END
ELSE
BEGIN

    PRINT 'authentication_settings table already exists.';
    PRINT 'No existing records or columns have been modified.';

END;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;
GO

IF OBJECT_ID(
    N'authentication_settings',
    N'U'
) IS NULL
BEGIN

    CREATE TABLE [authentication_settings]
    (
        --------------------------------------------------
        -- 1. Configuration identification
        --------------------------------------------------

        [settings_id] [bigint] NOT NULL,
        [settings_version] [bigint] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 2. Login policy
        --------------------------------------------------

        [password_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_otp_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [mobile_otp_login_enabled] [bit] NOT NULL
            DEFAULT (0),

        [max_failed_login_attempts] [int] NOT NULL
            DEFAULT (5),

        [account_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 3. Password policy
        --------------------------------------------------

        [password_min_length] [int] NOT NULL
            DEFAULT (15),

        [password_max_length] [int] NOT NULL
            DEFAULT (128),

        [password_uppercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_lowercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_numeric_required] [bit] NOT NULL
            DEFAULT (0),

        [password_special_char_required] [bit] NOT NULL
            DEFAULT (0),

        [password_spaces_allowed] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_enabled] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_days] [int] NOT NULL
            DEFAULT (90),

        [password_first_reminder_days] [int] NOT NULL
            DEFAULT (15),

        [password_second_reminder_days] [int] NOT NULL
            DEFAULT (7),

        [password_history_count] [int] NOT NULL
            DEFAULT (5),

        [compromised_password_check_enabled] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 4. Login OTP policy
        --------------------------------------------------

        [otp_length] [int] NOT NULL
            DEFAULT (6),

        [otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [otp_resend_interval_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_max_requests_per_user_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 5. Password recovery policy
        --------------------------------------------------

        [password_recovery_enabled] [bit] NOT NULL
            DEFAULT (1),

        [recovery_otp_length] [int] NOT NULL
            DEFAULT (6),

        [recovery_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [password_reset_token_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 6. Email verification policy
        --------------------------------------------------

        [email_verification_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_change_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_verification_otp_length] [int] NOT NULL
            DEFAULT (6),

        [email_verification_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [email_verification_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [email_verification_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [email_verification_max_requests_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 7. Password login rate limiting
        --------------------------------------------------

        [password_login_ip_max_requests] [int] NOT NULL
            DEFAULT (60),

        [password_login_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_login_identifier_max_requests] [int] NOT NULL
            DEFAULT (15),

        [password_login_identifier_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 8. OTP rate limiting
        --------------------------------------------------

        [otp_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [otp_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [otp_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [otp_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_destination_max_requests] [int] NOT NULL
            DEFAULT (5),

        [otp_destination_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        --------------------------------------------------
        -- 9. Password recovery rate limiting
        --------------------------------------------------

        [recovery_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [recovery_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_email_max_requests] [int] NOT NULL
            DEFAULT (5),

        [recovery_email_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [recovery_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_reset_ip_max_requests] [int] NOT NULL
            DEFAULT (20),

        [password_reset_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 10. Password change rate limiting
        --------------------------------------------------

        [password_change_ip_max_requests] [int] NOT NULL
            DEFAULT (30),

        [password_change_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_change_user_max_requests] [int] NOT NULL
            DEFAULT (5),

        [password_change_user_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 11. CAPTCHA policy
        --------------------------------------------------

        [captcha_enabled] [bit] NOT NULL
            DEFAULT (0),

        [captcha_free_attempts] [int] NOT NULL
            DEFAULT (3),

        [captcha_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 12. Session policy
        --------------------------------------------------

        [session_idle_timeout_minutes] [int] NOT NULL
            DEFAULT (15),

        [session_warning_minutes] [int] NOT NULL
            DEFAULT (2),

        [session_max_duration_hours] [int] NOT NULL
            DEFAULT (8),

        [multiple_sessions_allowed] [bit] NOT NULL
            DEFAULT (1),

        [max_active_sessions] [int] NOT NULL
            DEFAULT (3),

        [replace_oldest_session_allowed] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 13. JWT and refresh token policy
        --------------------------------------------------

        [jwt_access_token_expiry_minutes] [int] NOT NULL
            DEFAULT (60),

        [refresh_token_expiry_hours] [int] NOT NULL
            DEFAULT (8),

        [refresh_token_retention_days] [int] NOT NULL
            DEFAULT (90),

        --------------------------------------------------
        -- 14. Account security policy
        --------------------------------------------------

        [login_notification_default_enabled] [bit] NOT NULL
            DEFAULT (1),

        [security_alert_cooldown_minutes] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 15. Trusted device policy
        --------------------------------------------------

        [trusted_devices_enabled] [bit] NOT NULL
            DEFAULT (0),

        [trusted_device_validity_days] [int] NOT NULL
            DEFAULT (30),

        [max_trusted_devices_per_user] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 16. MFA policy
        --------------------------------------------------

        [mfa_enabled] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_super_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_challenge_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [mfa_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [mfa_recovery_code_count] [int] NOT NULL
            DEFAULT (10),

        --------------------------------------------------
        -- 17. IP access policy
        --------------------------------------------------

        [ip_access_enabled] [bit] NOT NULL
            DEFAULT (0),

        [ip_access_mode] [varchar](20) NOT NULL
            DEFAULT ('BLOCK_LIST'),

        --------------------------------------------------
        -- 18. Reauthentication policy
        --------------------------------------------------

        [reauth_validity_minutes] [int] NOT NULL
            DEFAULT (5),

        [reauth_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [reauth_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 19. Authentication maintenance policy
        --------------------------------------------------

        [maintenance_enabled] [bit] NOT NULL
            DEFAULT (0),

        [maintenance_block_new_logins] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_preserve_sessions] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_start_at] [datetime2](6) NULL,

        [maintenance_end_at] [datetime2](6) NULL,

        [maintenance_message] [nvarchar](500) NULL,

        --------------------------------------------------
        -- 20. Cleanup and retention policy
        --------------------------------------------------

        [otp_retention_days] [int] NOT NULL
            DEFAULT (30),

        [session_audit_retention_days] [int] NOT NULL
            DEFAULT (90),

        [mfa_challenge_retention_days] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 21. Audit information
        --------------------------------------------------

        [created_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,

        [modified_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [modified_by] [varchar](50) NOT NULL,

        [change_reason] [nvarchar](500) NOT NULL,

        --------------------------------------------------
        -- Primary key and singleton constraint
        --------------------------------------------------

        CONSTRAINT [PK_authentication_settings]
            PRIMARY KEY CLUSTERED ([settings_id]),

        CONSTRAINT [CK_auth_settings_singleton]
            CHECK ([settings_id] = 1),

        CONSTRAINT [CK_auth_settings_version]
            CHECK ([settings_version] >= 0),

        --------------------------------------------------
        -- Login constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_login_methods]
            CHECK (
                [password_login_enabled] = 1
                OR [email_otp_login_enabled] = 1
            ),

        CONSTRAINT [CK_auth_settings_login_attempts]
            CHECK (
                [max_failed_login_attempts]
                    BETWEEN 3 AND 10
            ),

        CONSTRAINT [CK_auth_settings_lock_duration]
            CHECK (
                [account_lock_duration_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Password constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_password_length]
            CHECK (
                [password_min_length] BETWEEN 15 AND 64
                AND [password_max_length] BETWEEN 64 AND 256
                AND [password_min_length] <= [password_max_length]
            ),

        CONSTRAINT [CK_auth_settings_password_expiry]
            CHECK (
                [password_expiry_days] BETWEEN 30 AND 365
                AND [password_first_reminder_days]
                    BETWEEN 1 AND 90
                AND [password_second_reminder_days]
                    BETWEEN 1 AND 30
                AND [password_first_reminder_days]
                    < [password_expiry_days]
                AND [password_second_reminder_days]
                    < [password_first_reminder_days]
            ),

        CONSTRAINT [CK_auth_settings_password_history]
            CHECK (
                [password_history_count] BETWEEN 1 AND 24
            ),

        --------------------------------------------------
        -- OTP constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_otp_policy]
            CHECK (
                [otp_length] BETWEEN 6 AND 8
                AND [otp_expiry_minutes] BETWEEN 1 AND 10
                AND [otp_max_attempts] BETWEEN 3 AND 10
                AND [otp_resend_interval_seconds]
                    BETWEEN 30 AND 300
                AND [otp_resend_interval_seconds]
                    < ([otp_expiry_minutes] * 60)
                AND [otp_max_requests_per_user_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Password recovery constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_recovery_policy]
            CHECK (
                [recovery_otp_length] BETWEEN 6 AND 8
                AND [recovery_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [recovery_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [recovery_otp_resend_seconds]
                    BETWEEN 30 AND 300
                AND [recovery_otp_resend_seconds]
                    < ([recovery_otp_expiry_minutes] * 60)
                AND [password_reset_token_expiry_minutes]
                    BETWEEN 1 AND 15
            ),

        --------------------------------------------------
        -- Email verification constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_email_policy]
            CHECK (
                [email_verification_otp_length]
                    BETWEEN 6 AND 8
                AND [email_verification_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [email_verification_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [email_verification_resend_seconds]
                    BETWEEN 30 AND 300
                AND [email_verification_resend_seconds]
                    < ([email_verification_otp_expiry_minutes] * 60)
                AND [email_verification_max_requests_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Rate limit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_rate_requests]
            CHECK (
                [password_login_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_login_identifier_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_destination_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_email_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_reset_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_user_max_requests]
                    BETWEEN 1 AND 1000
            ),

        CONSTRAINT [CK_auth_settings_rate_windows]
            CHECK (
                [password_login_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_login_identifier_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_destination_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_email_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_reset_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_user_window_seconds]
                    BETWEEN 10 AND 86400
            ),

        --------------------------------------------------
        -- CAPTCHA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_captcha]
            CHECK (
                [captcha_free_attempts] BETWEEN 1 AND 10
                AND [captcha_window_seconds]
                    BETWEEN 60 AND 86400
            ),

        --------------------------------------------------
        -- Session constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_session_timeout]
            CHECK (
                [session_idle_timeout_minutes]
                    BETWEEN 5 AND 120
                AND [session_warning_minutes]
                    BETWEEN 1 AND 10
                AND [session_max_duration_hours]
                    BETWEEN 1 AND 24
                AND [session_warning_minutes]
                    < [session_idle_timeout_minutes]
                AND [session_idle_timeout_minutes]
                    <= ([session_max_duration_hours] * 60)
            ),

        CONSTRAINT [CK_auth_settings_session_limit]
            CHECK (
                [max_active_sessions] BETWEEN 1 AND 10
                AND (
                    [multiple_sessions_allowed] = 1
                    OR [max_active_sessions] = 1
                )
            ),

        --------------------------------------------------
        -- JWT constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_jwt_policy]
            CHECK (
                [jwt_access_token_expiry_minutes]
                    BETWEEN 5 AND 60
                AND [refresh_token_expiry_hours]
                    BETWEEN 1 AND 24
                AND [jwt_access_token_expiry_minutes]
                    <= ([session_max_duration_hours] * 60)
                AND [refresh_token_expiry_hours]
                    <= [session_max_duration_hours]
                AND [refresh_token_retention_days]
                    BETWEEN 30 AND 365
            ),

        --------------------------------------------------
        -- Account security constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_alert_cooldown]
            CHECK (
                [security_alert_cooldown_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Trusted device constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_trusted_devices]
            CHECK (
                [trusted_device_validity_days]
                    BETWEEN 1 AND 90
                AND [max_trusted_devices_per_user]
                    BETWEEN 1 AND 10
            ),

        --------------------------------------------------
        -- MFA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_mfa_policy]
            CHECK (
                [mfa_challenge_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [mfa_max_attempts]
                    BETWEEN 3 AND 10
                AND [mfa_recovery_code_count]
                    BETWEEN 5 AND 10
                AND (
                    [mfa_enabled] = 1
                    OR (
                        [mfa_required_super_admin] = 0
                        AND [mfa_required_admin] = 0
                    )
                )
            ),

        --------------------------------------------------
        -- IP access constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_ip_mode]
            CHECK (
                [ip_access_mode] IN (
                    'BLOCK_LIST',
                    'ALLOW_LIST'
                )
            ),

        --------------------------------------------------
        -- Reauthentication constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_reauth_policy]
            CHECK (
                [reauth_validity_minutes]
                    BETWEEN 1 AND 10
                AND [reauth_max_attempts]
                    BETWEEN 3 AND 10
                AND [reauth_lock_duration_minutes]
                    BETWEEN 5 AND 60
            ),

        --------------------------------------------------
        -- Maintenance constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_maintenance_dates]
            CHECK (
                [maintenance_start_at] IS NULL
                OR [maintenance_end_at] IS NULL
                OR [maintenance_end_at] > [maintenance_start_at]
            ),

        --------------------------------------------------
        -- Retention constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_retention]
            CHECK (
                [otp_retention_days] BETWEEN 7 AND 365
                AND [session_audit_retention_days]
                    BETWEEN 30 AND 365
                AND [mfa_challenge_retention_days]
                    BETWEEN 7 AND 365
            ),

        --------------------------------------------------
        -- Audit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_change_reason]
            CHECK (
                LEN(LTRIM(RTRIM([change_reason]))) > 0
            )
    );

    PRINT 'authentication_settings table created successfully.';

END
ELSE
BEGIN

    PRINT 'authentication_settings table already exists.';
    PRINT 'No existing records or columns have been modified.';

END;
GO


USE [CinematographyDB];
GO

SET XACT_ABORT ON;
GO

IF OBJECT_ID(
    N'authentication_settings',
    N'U'
) IS NULL
BEGIN

    CREATE TABLE [authentication_settings]
    (
        --------------------------------------------------
        -- 1. Configuration identification
        --------------------------------------------------

        [settings_id] [bigint] NOT NULL,
        [settings_version] [bigint] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 2. Login policy
        --------------------------------------------------

        [password_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_otp_login_enabled] [bit] NOT NULL
            DEFAULT (1),

        [mobile_otp_login_enabled] [bit] NOT NULL
            DEFAULT (0),

        [max_failed_login_attempts] [int] NOT NULL
            DEFAULT (5),

        [account_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 3. Password policy
        --------------------------------------------------

        [password_min_length] [int] NOT NULL
            DEFAULT (15),

        [password_max_length] [int] NOT NULL
            DEFAULT (128),

        [password_uppercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_lowercase_required] [bit] NOT NULL
            DEFAULT (0),

        [password_numeric_required] [bit] NOT NULL
            DEFAULT (0),

        [password_special_char_required] [bit] NOT NULL
            DEFAULT (0),

        [password_spaces_allowed] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_enabled] [bit] NOT NULL
            DEFAULT (1),

        [password_expiry_days] [int] NOT NULL
            DEFAULT (90),

        [password_first_reminder_days] [int] NOT NULL
            DEFAULT (15),

        [password_second_reminder_days] [int] NOT NULL
            DEFAULT (7),

        [password_history_count] [int] NOT NULL
            DEFAULT (5),

        [compromised_password_check_enabled] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 4. Login OTP policy
        --------------------------------------------------

        [otp_length] [int] NOT NULL
            DEFAULT (6),

        [otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [otp_resend_interval_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_max_requests_per_user_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 5. Password recovery policy
        --------------------------------------------------

        [password_recovery_enabled] [bit] NOT NULL
            DEFAULT (1),

        [recovery_otp_length] [int] NOT NULL
            DEFAULT (6),

        [recovery_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [recovery_otp_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [password_reset_token_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 6. Email verification policy
        --------------------------------------------------

        [email_verification_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_change_enabled] [bit] NOT NULL
            DEFAULT (1),

        [email_verification_otp_length] [int] NOT NULL
            DEFAULT (6),

        [email_verification_otp_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [email_verification_otp_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [email_verification_resend_seconds] [int] NOT NULL
            DEFAULT (60),

        [email_verification_max_requests_hour] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 7. Password login rate limiting
        --------------------------------------------------

        [password_login_ip_max_requests] [int] NOT NULL
            DEFAULT (60),

        [password_login_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_login_identifier_max_requests] [int] NOT NULL
            DEFAULT (15),

        [password_login_identifier_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 8. OTP rate limiting
        --------------------------------------------------

        [otp_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [otp_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [otp_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [otp_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (60),

        [otp_destination_max_requests] [int] NOT NULL
            DEFAULT (5),

        [otp_destination_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        --------------------------------------------------
        -- 9. Password recovery rate limiting
        --------------------------------------------------

        [recovery_ip_send_max_requests] [int] NOT NULL
            DEFAULT (20),

        [recovery_ip_send_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_email_max_requests] [int] NOT NULL
            DEFAULT (5),

        [recovery_email_window_seconds] [int] NOT NULL
            DEFAULT (3600),

        [recovery_ip_verify_max_requests] [int] NOT NULL
            DEFAULT (30),

        [recovery_ip_verify_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_reset_ip_max_requests] [int] NOT NULL
            DEFAULT (20),

        [password_reset_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 10. Password change rate limiting
        --------------------------------------------------

        [password_change_ip_max_requests] [int] NOT NULL
            DEFAULT (30),

        [password_change_ip_window_seconds] [int] NOT NULL
            DEFAULT (900),

        [password_change_user_max_requests] [int] NOT NULL
            DEFAULT (5),

        [password_change_user_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 11. CAPTCHA policy
        --------------------------------------------------

        [captcha_enabled] [bit] NOT NULL
            DEFAULT (0),

        [captcha_free_attempts] [int] NOT NULL
            DEFAULT (3),

        [captcha_window_seconds] [int] NOT NULL
            DEFAULT (900),

        --------------------------------------------------
        -- 12. Session policy
        --------------------------------------------------

        [session_idle_timeout_minutes] [int] NOT NULL
            DEFAULT (15),

        [session_warning_minutes] [int] NOT NULL
            DEFAULT (2),

        [session_max_duration_hours] [int] NOT NULL
            DEFAULT (8),

        [multiple_sessions_allowed] [bit] NOT NULL
            DEFAULT (1),

        [max_active_sessions] [int] NOT NULL
            DEFAULT (3),

        [replace_oldest_session_allowed] [bit] NOT NULL
            DEFAULT (0),

        --------------------------------------------------
        -- 13. JWT and refresh token policy
        --------------------------------------------------

        [jwt_access_token_expiry_minutes] [int] NOT NULL
            DEFAULT (60),

        [refresh_token_expiry_hours] [int] NOT NULL
            DEFAULT (8),

        [refresh_token_retention_days] [int] NOT NULL
            DEFAULT (90),

        --------------------------------------------------
        -- 14. Account security policy
        --------------------------------------------------

        [login_notification_default_enabled] [bit] NOT NULL
            DEFAULT (1),

        [security_alert_cooldown_minutes] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 15. Trusted device policy
        --------------------------------------------------

        [trusted_devices_enabled] [bit] NOT NULL
            DEFAULT (0),

        [trusted_device_validity_days] [int] NOT NULL
            DEFAULT (30),

        [max_trusted_devices_per_user] [int] NOT NULL
            DEFAULT (5),

        --------------------------------------------------
        -- 16. MFA policy
        --------------------------------------------------

        [mfa_enabled] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_super_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_required_admin] [bit] NOT NULL
            DEFAULT (0),

        [mfa_challenge_expiry_minutes] [int] NOT NULL
            DEFAULT (5),

        [mfa_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [mfa_recovery_code_count] [int] NOT NULL
            DEFAULT (10),

        --------------------------------------------------
        -- 17. IP access policy
        --------------------------------------------------

        [ip_access_enabled] [bit] NOT NULL
            DEFAULT (0),

        [ip_access_mode] [varchar](20) NOT NULL
            DEFAULT ('BLOCK_LIST'),

        --------------------------------------------------
        -- 18. Reauthentication policy
        --------------------------------------------------

        [reauth_validity_minutes] [int] NOT NULL
            DEFAULT (5),

        [reauth_max_attempts] [int] NOT NULL
            DEFAULT (5),

        [reauth_lock_duration_minutes] [int] NOT NULL
            DEFAULT (15),

        --------------------------------------------------
        -- 19. Authentication maintenance policy
        --------------------------------------------------

        [maintenance_enabled] [bit] NOT NULL
            DEFAULT (0),

        [maintenance_block_new_logins] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_preserve_sessions] [bit] NOT NULL
            DEFAULT (1),

        [maintenance_start_at] [datetime2](6) NULL,

        [maintenance_end_at] [datetime2](6) NULL,

        [maintenance_message] [nvarchar](500) NULL,

        --------------------------------------------------
        -- 20. Cleanup and retention policy
        --------------------------------------------------

        [otp_retention_days] [int] NOT NULL
            DEFAULT (30),

        [session_audit_retention_days] [int] NOT NULL
            DEFAULT (90),

        [mfa_challenge_retention_days] [int] NOT NULL
            DEFAULT (30),

        --------------------------------------------------
        -- 21. Audit information
        --------------------------------------------------

        [created_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,

        [modified_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [modified_by] [varchar](50) NOT NULL,

        [change_reason] [nvarchar](500) NOT NULL,

        --------------------------------------------------
        -- Primary key and singleton constraint
        --------------------------------------------------

        CONSTRAINT [PK_authentication_settings]
            PRIMARY KEY CLUSTERED ([settings_id]),

        CONSTRAINT [CK_auth_settings_singleton]
            CHECK ([settings_id] = 1),

        CONSTRAINT [CK_auth_settings_version]
            CHECK ([settings_version] >= 0),

        --------------------------------------------------
        -- Login constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_login_methods]
            CHECK (
                [password_login_enabled] = 1
                OR [email_otp_login_enabled] = 1
            ),

        CONSTRAINT [CK_auth_settings_login_attempts]
            CHECK (
                [max_failed_login_attempts]
                    BETWEEN 3 AND 10
            ),

        CONSTRAINT [CK_auth_settings_lock_duration]
            CHECK (
                [account_lock_duration_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Password constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_password_length]
            CHECK (
                [password_min_length] BETWEEN 15 AND 64
                AND [password_max_length] BETWEEN 64 AND 256
                AND [password_min_length] <= [password_max_length]
            ),

        CONSTRAINT [CK_auth_settings_password_expiry]
            CHECK (
                [password_expiry_days] BETWEEN 30 AND 365
                AND [password_first_reminder_days]
                    BETWEEN 1 AND 90
                AND [password_second_reminder_days]
                    BETWEEN 1 AND 30
                AND [password_first_reminder_days]
                    < [password_expiry_days]
                AND [password_second_reminder_days]
                    < [password_first_reminder_days]
            ),

        CONSTRAINT [CK_auth_settings_password_history]
            CHECK (
                [password_history_count] BETWEEN 1 AND 24
            ),

        --------------------------------------------------
        -- OTP constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_otp_policy]
            CHECK (
                [otp_length] BETWEEN 6 AND 8
                AND [otp_expiry_minutes] BETWEEN 1 AND 10
                AND [otp_max_attempts] BETWEEN 3 AND 10
                AND [otp_resend_interval_seconds]
                    BETWEEN 30 AND 300
                AND [otp_resend_interval_seconds]
                    < ([otp_expiry_minutes] * 60)
                AND [otp_max_requests_per_user_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Password recovery constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_recovery_policy]
            CHECK (
                [recovery_otp_length] BETWEEN 6 AND 8
                AND [recovery_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [recovery_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [recovery_otp_resend_seconds]
                    BETWEEN 30 AND 300
                AND [recovery_otp_resend_seconds]
                    < ([recovery_otp_expiry_minutes] * 60)
                AND [password_reset_token_expiry_minutes]
                    BETWEEN 1 AND 15
            ),

        --------------------------------------------------
        -- Email verification constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_email_policy]
            CHECK (
                [email_verification_otp_length]
                    BETWEEN 6 AND 8
                AND [email_verification_otp_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [email_verification_otp_max_attempts]
                    BETWEEN 3 AND 10
                AND [email_verification_resend_seconds]
                    BETWEEN 30 AND 300
                AND [email_verification_resend_seconds]
                    < ([email_verification_otp_expiry_minutes] * 60)
                AND [email_verification_max_requests_hour]
                    BETWEEN 1 AND 20
            ),

        --------------------------------------------------
        -- Rate limit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_rate_requests]
            CHECK (
                [password_login_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_login_identifier_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [otp_destination_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_send_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_email_max_requests]
                    BETWEEN 1 AND 1000
                AND [recovery_ip_verify_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_reset_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_ip_max_requests]
                    BETWEEN 1 AND 1000
                AND [password_change_user_max_requests]
                    BETWEEN 1 AND 1000
            ),

        CONSTRAINT [CK_auth_settings_rate_windows]
            CHECK (
                [password_login_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_login_identifier_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [otp_destination_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_send_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_email_window_seconds]
                    BETWEEN 10 AND 86400
                AND [recovery_ip_verify_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_reset_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_ip_window_seconds]
                    BETWEEN 10 AND 86400
                AND [password_change_user_window_seconds]
                    BETWEEN 10 AND 86400
            ),

        --------------------------------------------------
        -- CAPTCHA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_captcha]
            CHECK (
                [captcha_free_attempts] BETWEEN 1 AND 10
                AND [captcha_window_seconds]
                    BETWEEN 60 AND 86400
            ),

        --------------------------------------------------
        -- Session constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_session_timeout]
            CHECK (
                [session_idle_timeout_minutes]
                    BETWEEN 5 AND 120
                AND [session_warning_minutes]
                    BETWEEN 1 AND 10
                AND [session_max_duration_hours]
                    BETWEEN 1 AND 24
                AND [session_warning_minutes]
                    < [session_idle_timeout_minutes]
                AND [session_idle_timeout_minutes]
                    <= ([session_max_duration_hours] * 60)
            ),

        CONSTRAINT [CK_auth_settings_session_limit]
            CHECK (
                [max_active_sessions] BETWEEN 1 AND 10
                AND (
                    [multiple_sessions_allowed] = 1
                    OR [max_active_sessions] = 1
                )
            ),

        --------------------------------------------------
        -- JWT constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_jwt_policy]
            CHECK (
                [jwt_access_token_expiry_minutes]
                    BETWEEN 5 AND 60
                AND [refresh_token_expiry_hours]
                    BETWEEN 1 AND 24
                AND [jwt_access_token_expiry_minutes]
                    <= ([session_max_duration_hours] * 60)
                AND [refresh_token_expiry_hours]
                    <= [session_max_duration_hours]
                AND [refresh_token_retention_days]
                    BETWEEN 30 AND 365
            ),

        --------------------------------------------------
        -- Account security constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_alert_cooldown]
            CHECK (
                [security_alert_cooldown_minutes]
                    BETWEEN 5 AND 1440
            ),

        --------------------------------------------------
        -- Trusted device constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_trusted_devices]
            CHECK (
                [trusted_device_validity_days]
                    BETWEEN 1 AND 90
                AND [max_trusted_devices_per_user]
                    BETWEEN 1 AND 10
            ),

        --------------------------------------------------
        -- MFA constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_mfa_policy]
            CHECK (
                [mfa_challenge_expiry_minutes]
                    BETWEEN 1 AND 10
                AND [mfa_max_attempts]
                    BETWEEN 3 AND 10
                AND [mfa_recovery_code_count]
                    BETWEEN 5 AND 10
                AND (
                    [mfa_enabled] = 1
                    OR (
                        [mfa_required_super_admin] = 0
                        AND [mfa_required_admin] = 0
                    )
                )
            ),

        --------------------------------------------------
        -- IP access constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_ip_mode]
            CHECK (
                [ip_access_mode] IN (
                    'BLOCK_LIST',
                    'ALLOW_LIST'
                )
            ),

        --------------------------------------------------
        -- Reauthentication constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_reauth_policy]
            CHECK (
                [reauth_validity_minutes]
                    BETWEEN 1 AND 10
                AND [reauth_max_attempts]
                    BETWEEN 3 AND 10
                AND [reauth_lock_duration_minutes]
                    BETWEEN 5 AND 60
            ),

        --------------------------------------------------
        -- Maintenance constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_maintenance_dates]
            CHECK (
                [maintenance_start_at] IS NULL
                OR [maintenance_end_at] IS NULL
                OR [maintenance_end_at] > [maintenance_start_at]
            ),

        --------------------------------------------------
        -- Retention constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_retention]
            CHECK (
                [otp_retention_days] BETWEEN 7 AND 365
                AND [session_audit_retention_days]
                    BETWEEN 30 AND 365
                AND [mfa_challenge_retention_days]
                    BETWEEN 7 AND 365
            ),

        --------------------------------------------------
        -- Audit constraints
        --------------------------------------------------

        CONSTRAINT [CK_auth_settings_change_reason]
            CHECK (
                LEN(LTRIM(RTRIM([change_reason]))) > 0
            )
    );

    PRINT 'authentication_settings table created successfully.';

END
ELSE
BEGIN

    PRINT 'authentication_settings table already exists.';
    PRINT 'No existing records or columns have been modified.';

END;
GO



USE [CinematographyDB];
GO

SET XACT_ABORT ON;
GO

----------------------------------------------------------
-- Phase 5.3.2
-- Authentication Settings History
----------------------------------------------------------

BEGIN TRY

    IF OBJECT_ID(N'authentication_settings', N'U') IS NULL
    BEGIN
        THROW 50001,
            'authentication_settings table does not exist. Complete Step 5.3.1 first.',
            1;
    END;

    BEGIN TRANSACTION;

    ------------------------------------------------------
    -- 1. Create history sequence
    ------------------------------------------------------

    IF OBJECT_ID(
        N'authentication_settings_history_id_seq',
        N'SO'
    ) IS NULL
    BEGIN

        CREATE SEQUENCE
            [authentication_settings_history_id_seq]
            AS [bigint]
            START WITH 1
            INCREMENT BY 1
            NO CYCLE
            CACHE 50;

        PRINT 'Authentication settings history sequence created.';

    END;

    ------------------------------------------------------
    -- 2. Create authentication settings history table
    ------------------------------------------------------

    IF OBJECT_ID(
        N'authentication_settings_history',
        N'U'
    ) IS NULL
    BEGIN

        CREATE TABLE [authentication_settings_history]
        (
            ----------------------------------------------
            -- Identification
            ----------------------------------------------

            [history_id] [bigint] NOT NULL
                CONSTRAINT [DF_auth_settings_history_id]
                DEFAULT (NEXT VALUE FOR [authentication_settings_history_id_seq]),

            [settings_id] [bigint] NOT NULL,

            ----------------------------------------------
            -- Configuration version information
            ----------------------------------------------

            [previous_version] [bigint] NULL,

            [new_version] [bigint] NOT NULL,

            [snapshot_schema_version] [int] NOT NULL
                DEFAULT (1),

            ----------------------------------------------
            -- Action information
            ----------------------------------------------

            [action_type] [varchar](20) NOT NULL,

            [policy_category] [varchar](50) NOT NULL,

            ----------------------------------------------
            -- Configuration snapshots
            ----------------------------------------------

            [previous_settings] [nvarchar](max) NULL,

            [new_settings] [nvarchar](max) NOT NULL,

            [changed_fields] [nvarchar](max) NULL,

            ----------------------------------------------
            -- Configuration restoration
            ----------------------------------------------

            [restored_from_version] [bigint] NULL,

            ----------------------------------------------
            -- User and request information
            ----------------------------------------------

            [changed_by_user_id] [bigint] NULL,

            [changed_by] [varchar](50) NOT NULL,

            [changed_at] [datetime2](6) NOT NULL
                DEFAULT (SYSUTCDATETIME()),

            [change_reason] [nvarchar](500) NOT NULL,

            [ip_address] [varchar](45) NULL,

            [user_agent] [nvarchar](1000) NULL,

            [correlation_id] [varchar](100) NULL,

            ----------------------------------------------
            -- Primary key
            ----------------------------------------------

            CONSTRAINT [PK_authentication_settings_history]
                PRIMARY KEY CLUSTERED ([history_id]),

            ----------------------------------------------
            -- Foreign key
            ----------------------------------------------

            CONSTRAINT [FK_auth_settings_history_settings]
                FOREIGN KEY ([settings_id])
                REFERENCES
                    [authentication_settings] ([settings_id]),

            ----------------------------------------------
            -- Unique configuration version
            ----------------------------------------------

            CONSTRAINT [UQ_auth_settings_history_version]
                UNIQUE ([settings_id], [new_version]),

            ----------------------------------------------
            -- Valid action types
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_action]
                CHECK (
                    [action_type] IN (
                        'INITIALIZE',
                        'UPDATE',
                        'RESTORE'
                    )
                ),

            ----------------------------------------------
            -- Valid policy categories
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_category]
                CHECK (
                    [policy_category] IN (
                        'ALL',
                        'LOGIN',
                        'PASSWORD',
                        'OTP',
                        'PASSWORD_RECOVERY',
                        'EMAIL_VERIFICATION',
                        'RATE_LIMIT',
                        'CAPTCHA',
                        'SESSION',
                        'JWT',
                        'ACCOUNT_SECURITY',
                        'TRUSTED_DEVICE',
                        'MFA',
                        'IP_ACCESS',
                        'REAUTHENTICATION',
                        'MAINTENANCE',
                        'DATA_RETENTION',
                        'ADVANCED_SECURITY'
                    )
                ),

            ----------------------------------------------
            -- Configuration version validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_version]
                CHECK (
                    [new_version] >= 0
                    AND
                    (
                        (
                            [action_type] = 'INITIALIZE'
                            AND [previous_version] IS NULL
                            AND [new_version] = 0
                        )
                        OR
                        (
                            [action_type] IN ('UPDATE', 'RESTORE')
                            AND [previous_version] IS NOT NULL
                            AND [previous_version] >= 0
                            AND [new_version] - 1 = [previous_version]
                        )
                    )
                ),

            ----------------------------------------------
            -- Previous configuration validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_previous_json]
                CHECK (
                    (
                        [action_type] = 'INITIALIZE'
                        AND [previous_settings] IS NULL
                    )
                    OR
                    (
                        [action_type] IN ('UPDATE', 'RESTORE')
                        AND [previous_settings] IS NOT NULL
                        AND ISJSON([previous_settings]) = 1
                    )
                ),

            ----------------------------------------------
            -- New configuration JSON validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_new_json]
                CHECK (
                    ISJSON([new_settings]) = 1
                ),

            ----------------------------------------------
            -- Changed fields JSON validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_changed_json]
                CHECK (
                    (
                        [action_type] = 'INITIALIZE'
                        AND [changed_fields] IS NULL
                    )
                    OR
                    (
                        [action_type] IN ('UPDATE', 'RESTORE')
                        AND [changed_fields] IS NOT NULL
                        AND ISJSON([changed_fields]) = 1
                    )
                ),

            ----------------------------------------------
            -- Restoration validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_restore]
                CHECK (
                    (
                        [action_type] = 'RESTORE'
                        AND [restored_from_version] IS NOT NULL
                        AND [restored_from_version] >= 0
                        AND [restored_from_version] < [previous_version]
                    )
                    OR
                    (
                        [action_type] IN ('INITIALIZE', 'UPDATE')
                        AND [restored_from_version] IS NULL
                    )
                ),

            ----------------------------------------------
            -- Snapshot schema validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_schema_version]
                CHECK (
                    [snapshot_schema_version] >= 1
                ),

            ----------------------------------------------
            -- Changed by validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_changed_by]
                CHECK (
                    LEN(LTRIM(RTRIM([changed_by]))) > 0
                ),

            ----------------------------------------------
            -- Change reason validation
            ----------------------------------------------

            CONSTRAINT [CK_auth_settings_history_reason]
                CHECK (
                    LEN(LTRIM(RTRIM([change_reason]))) > 0
                )
        );

        PRINT 'authentication_settings_history table created successfully.';

    END
    ELSE
    BEGIN

        PRINT 'authentication_settings_history table already exists.';

    END;

    ------------------------------------------------------
    -- 3. Index for date-based search and pagination
    ------------------------------------------------------

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.indexes
        WHERE [name] = 'IX_auth_settings_history_changed_at'
          AND [object_id] =
              OBJECT_ID(N'authentication_settings_history')
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_auth_settings_history_changed_at]
        ON [authentication_settings_history]
        (
            [changed_at] DESC,
            [history_id] DESC
        )
        INCLUDE
        (
            [settings_id],
            [new_version],
            [action_type],
            [policy_category],
            [changed_by]
        );

    END;

    ------------------------------------------------------
    -- 4. Index for user-based history search
    ------------------------------------------------------

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.indexes
        WHERE [name] = 'IX_auth_settings_history_user'
          AND [object_id] =
              OBJECT_ID(N'authentication_settings_history')
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_auth_settings_history_user]
        ON [authentication_settings_history]
        (
            [changed_by_user_id],
            [changed_at] DESC
        );

    END;

    ------------------------------------------------------
    -- 5. Index for policy category search
    ------------------------------------------------------

    IF NOT EXISTS
    (
        SELECT 1
        FROM sys.indexes
        WHERE [name] = 'IX_auth_settings_history_category'
          AND [object_id] =
              OBJECT_ID(N'authentication_settings_history')
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_auth_settings_history_category]
        ON [authentication_settings_history]
        (
            [policy_category],
            [changed_at] DESC
        );

    END;

    -- Create history protection trigger in the same transaction.
    EXEC sys.sp_executesql N'CREATE OR ALTER TRIGGER
    [TR_auth_settings_history_immutable]
ON [authentication_settings_history]
AFTER UPDATE, DELETE
AS
BEGIN

    SET NOCOUNT ON;

    IF EXISTS (SELECT 1 FROM deleted)
    BEGIN

        THROW 50002,
            ''Authentication settings history cannot be modified or deleted.'',
            1;

    END;

END;';

    COMMIT TRANSACTION;

    PRINT 'Step 5.3.2 completed successfully.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
    BEGIN
        ROLLBACK TRANSACTION;
    END;

    THROW;

END CATCH;
GO


USE [CinematographyDB];
GO
SET XACT_ABORT ON;
GO

-- Phase 5.3.3: execute on development first.
BEGIN TRY
    BEGIN TRANSACTION;

    IF OBJECT_ID(N'authentication_settings', N'U') IS NULL
        THROW 50003, 'Complete Step 5.3.1 first.', 1;
    IF OBJECT_ID(N'authentication_settings_history', N'U') IS NULL
        THROW 50004, 'Complete Step 5.3.2 first.', 1;

    IF OBJECT_ID(N'authentication_ip_rules_id_seq', N'SO') IS NULL
        CREATE SEQUENCE [authentication_ip_rules_id_seq]
            AS bigint START WITH 1 INCREMENT BY 1 NO CYCLE CACHE 50;

    IF OBJECT_ID(N'authentication_ip_rules', N'U') IS NULL
    BEGIN
        CREATE TABLE [authentication_ip_rules]
        (
            [rule_id] bigint NOT NULL
                CONSTRAINT [DF_auth_ip_rule_id] DEFAULT
                    (NEXT VALUE FOR [authentication_ip_rules_id_seq]),
            [settings_id] bigint NOT NULL DEFAULT (1),
            [rule_version] bigint NOT NULL DEFAULT (0),
            [rule_name] nvarchar(100) NOT NULL,
            [rule_type] varchar(10) NOT NULL,
            [ip_version] tinyint NOT NULL,
            [ip_address] varchar(45) NOT NULL,
            [network_address] varbinary(16) NOT NULL,
            [prefix_length] tinyint NOT NULL,
            [priority] int NOT NULL DEFAULT (100),
            [active] bit NOT NULL DEFAULT (1),
            [starts_at] datetime2(6) NULL,
            [ends_at] datetime2(6) NULL,
            [description] nvarchar(500) NULL,
            [change_reason] nvarchar(500) NOT NULL,
            [created_at] datetime2(6) NOT NULL DEFAULT (SYSUTCDATETIME()),
            [created_by] varchar(50) NOT NULL,
            [modified_at] datetime2(6) NOT NULL DEFAULT (SYSUTCDATETIME()),
            [modified_by] varchar(50) NOT NULL,

            CONSTRAINT [PK_authentication_ip_rules]
                PRIMARY KEY CLUSTERED ([rule_id]),
            CONSTRAINT [FK_auth_ip_rules_settings]
                FOREIGN KEY ([settings_id]) REFERENCES [authentication_settings] ([settings_id]),
            CONSTRAINT [UQ_auth_ip_rules_network]
                UNIQUE ([settings_id], [rule_type], [ip_version], [network_address], [prefix_length]),
            CONSTRAINT [CK_auth_ip_rules_version] CHECK ([rule_version] >= 0),
            CONSTRAINT [CK_auth_ip_rules_type] CHECK ([rule_type] IN ('ALLOW', 'BLOCK')),
            CONSTRAINT [CK_auth_ip_rules_address] CHECK (
                ([ip_version] = 4 AND DATALENGTH([network_address]) = 4 AND [prefix_length] BETWEEN 0 AND 32)
                OR ([ip_version] = 6 AND DATALENGTH([network_address]) = 16 AND [prefix_length] BETWEEN 0 AND 128)),
            CONSTRAINT [CK_auth_ip_rules_priority] CHECK ([priority] BETWEEN 1 AND 10000),
            CONSTRAINT [CK_auth_ip_rules_dates] CHECK (
                [starts_at] IS NULL OR [ends_at] IS NULL OR [ends_at] > [starts_at]),
            CONSTRAINT [CK_auth_ip_rules_text] CHECK (
                LEN(LTRIM(RTRIM([rule_name]))) > 0 AND LEN(LTRIM(RTRIM([ip_address]))) > 0
                AND LEN(LTRIM(RTRIM([change_reason]))) > 0
                AND LEN(LTRIM(RTRIM([created_by]))) > 0 AND LEN(LTRIM(RTRIM([modified_by]))) > 0)
        );
        PRINT 'authentication_ip_rules table created successfully.';
    END
    ELSE
        PRINT 'authentication_ip_rules table already exists; existing records preserved.';

    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'authentication_ip_rules') AND name = N'IX_auth_ip_rules_evaluation')
        CREATE NONCLUSTERED INDEX [IX_auth_ip_rules_evaluation]
            ON [authentication_ip_rules] ([settings_id], [active], [ip_version], [rule_type], [priority], [rule_id])
            INCLUDE ([network_address], [prefix_length], [starts_at], [ends_at]);

    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID(N'authentication_ip_rules') AND name = N'IX_auth_ip_rules_modified_at')
        CREATE NONCLUSTERED INDEX [IX_auth_ip_rules_modified_at]
            ON [authentication_ip_rules] ([modified_at] DESC, [rule_id] DESC);

    COMMIT TRANSACTION;
    PRINT 'Step 5.3.3 completed successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
