-- Apply in DEV before deploying the Java changes.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID(N'user_mfa_login_attempts',N'U') IS NULL
BEGIN
 CREATE TABLE user_mfa_login_attempts (
  attempt_id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,
  user_id bigint NOT NULL,
  attempted_at datetime2(6) NOT NULL
 );
 CREATE INDEX IX_mfa_login_attempt_user_time ON user_mfa_login_attempts(user_id,attempted_at);
 CREATE INDEX IX_mfa_login_attempt_time ON user_mfa_login_attempts(attempted_at);
END;
COMMIT;
