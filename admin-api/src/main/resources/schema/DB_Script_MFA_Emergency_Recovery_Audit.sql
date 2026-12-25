SET XACT_ABORT ON;
IF OBJECT_ID(N'user_mfa_emergency_recovery_audit',N'U') IS NULL
BEGIN
 CREATE TABLE user_mfa_emergency_recovery_audit (
 recovery_id bigint IDENTITY PRIMARY KEY, user_id bigint NOT NULL,
 ticket nvarchar(100) NOT NULL UNIQUE, approved_by nvarchar(128) NOT NULL,
 executed_by nvarchar(128) NOT NULL, created_at datetime2(6) NOT NULL DEFAULT SYSUTCDATETIME()
 );
END;
