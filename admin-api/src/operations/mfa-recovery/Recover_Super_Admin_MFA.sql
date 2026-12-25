-- Offline DBA operation only. Never run automatically on application startup.
-- Stop all admin-api instances and block authentication traffic before execution.
SET XACT_ABORT ON;
SET NOCOUNT ON;
DECLARE @user_id bigint = NULL; -- confirmed configured Super Admin ID
DECLARE @ticket nvarchar(100) = NULL; -- unique approved incident reference
DECLARE @approved_by nvarchar(128) = NULL; -- independent approver
DECLARE @code_hash varchar(64) = NULL; -- SHA-256 hex, NOT the recovery code
DECLARE @replacement_hash varchar(64) = NULL; -- second independently generated code
IF @replacement_hash IS NULL OR LEN(@replacement_hash) <> 64 OR @replacement_hash COLLATE Latin1_General_100_BIN2 LIKE '%[^0-9a-f]%' OR @replacement_hash=@code_hash
 THROW 50005, 'Distinct replacement hash required', 1;
IF @user_id IS NULL OR NULLIF(LTRIM(RTRIM(@ticket)), '') IS NULL
 OR NULLIF(LTRIM(RTRIM(@approved_by)), '') IS NULL OR @code_hash IS NULL
 OR LEN(@code_hash) <> 64 OR @code_hash COLLATE Latin1_General_100_BIN2 LIKE '%[^0-9a-f]%'
 THROW 50001, 'Explicit recovery inputs required', 1;
BEGIN TRY
 BEGIN TRANSACTION;
 IF NOT EXISTS (SELECT 1 FROM users WITH (UPDLOCK,HOLDLOCK)
  WHERE user_id=@user_id AND role_id=1 AND status='ACTIVE' AND admin_locked=0)
  THROW 50002, 'Active unlocked admin required', 1;
 IF NOT EXISTS (SELECT 1 FROM user_mfa WITH (UPDLOCK,HOLDLOCK) WHERE user_id=@user_id AND enabled=1)
  THROW 50003, 'Active MFA credential required', 1;
 IF EXISTS (SELECT 1 FROM user_mfa_recovery_codes WHERE user_id=@user_id AND code_hash IN (@code_hash,@replacement_hash))
  THROW 50004, 'Recovery code must be new', 1;
 INSERT user_mfa_emergency_recovery_audit(user_id,ticket,approved_by,executed_by)
 VALUES(@user_id,@ticket,@approved_by,ORIGINAL_LOGIN());
 UPDATE user_mfa_recovery_codes SET revoked_at=SYSUTCDATETIME()
 WHERE user_id=@user_id AND used_at IS NULL AND revoked_at IS NULL;
 INSERT user_mfa_recovery_codes(user_id,code_hash) VALUES(@user_id,@code_hash),(@user_id,@replacement_hash);
 UPDATE user_mfa_challenges SET consumed=1,consumed_at=SYSUTCDATETIME() WHERE user_id=@user_id AND consumed=0;
 DELETE FROM user_mfa_enrollment WHERE user_id=@user_id;
 INSERT user_session_audit(session_id,user_id,username,login_method,action,action_status,created_by)
 SELECT s.session_id,s.user_id,u.username,s.login_method,'SESSION_REVOKED','SUCCESS','SYSTEM'
 FROM user_sessions s JOIN users u ON u.user_id=s.user_id WHERE s.user_id=@user_id AND s.session_status='ACTIVE';
 UPDATE user_sessions SET session_status='REVOKED',revoked_at=SYSUTCDATETIME(),revocation_reason='MFA_EMERGENCY_RECOVERY',modified_at=SYSUTCDATETIME(),modified_by='SYSTEM'
 WHERE user_id=@user_id AND session_status='ACTIVE';
 UPDATE t SET token_status='REVOKED',revoked_at=SYSUTCDATETIME(),revocation_reason='MFA_EMERGENCY_RECOVERY',modified_at=SYSUTCDATETIME(),modified_by='SYSTEM'
 FROM refresh_tokens t JOIN user_sessions s ON s.session_id=t.session_id WHERE s.user_id=@user_id AND t.token_status='ACTIVE';
 COMMIT;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
