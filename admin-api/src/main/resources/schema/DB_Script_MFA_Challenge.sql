-- Run against the existing DEV database. Requires the base MFA tables.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID(N'user_mfa_challenges',N'U') IS NULL
 THROW 50020, 'Missing base MFA challenge table', 1;
IF COL_LENGTH(N'user_mfa_challenges',N'max_attempts') IS NULL
 ALTER TABLE user_mfa_challenges ADD max_attempts int NOT NULL CONSTRAINT DF_mfa_challenge_max_attempts DEFAULT(5) WITH VALUES;
IF COL_LENGTH(N'user_mfa_challenges',N'policy_version') IS NULL
 ALTER TABLE user_mfa_challenges ADD policy_version bigint NULL;
IF COL_LENGTH(N'user_mfa_challenges',N'created_at') IS NULL
 ALTER TABLE user_mfa_challenges ADD created_at datetime2(6) NULL;
IF COL_LENGTH(N'user_mfa_challenges',N'consumed_at') IS NULL
 ALTER TABLE user_mfa_challenges ADD consumed_at datetime2(6) NULL;
IF EXISTS(SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'CK_mfa_challenge_attempts')
 ALTER TABLE user_mfa_challenges DROP CONSTRAINT CK_mfa_challenge_attempts;
IF NOT EXISTS(SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'CK_mfa_challenge_dynamic_attempts')
 EXEC(N'ALTER TABLE user_mfa_challenges WITH CHECK ADD CONSTRAINT CK_mfa_challenge_dynamic_attempts CHECK(max_attempts BETWEEN 3 AND 10 AND attempts BETWEEN 0 AND max_attempts)');
COMMIT;
