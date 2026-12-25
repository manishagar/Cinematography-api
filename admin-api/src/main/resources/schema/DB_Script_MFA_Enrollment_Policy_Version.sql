-- Run before deploying updated admin-api. Existing pending enrollments must restart.
IF OBJECT_ID(N'user_mfa_enrollment', N'U') IS NULL
    THROW 50001, 'MFA enrollment table missing', 1;
IF COL_LENGTH('user_mfa_enrollment', 'policy_version') IS NULL
    ALTER TABLE user_mfa_enrollment ADD policy_version bigint NULL;
