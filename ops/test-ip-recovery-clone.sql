-- Run ONLY on an isolated restored database with no connected application.
-- This tests the recovery UPDATE, not real gateway recovery.
SET XACT_ABORT ON;
IF DB_NAME() <> 'CinematographyDB_IPRecoveryTest' THROW 50001, 'Use isolated recovery test database', 1;
BEGIN TRY
 BEGIN TRANSACTION;
 IF (SELECT COUNT(*) FROM dbo.authentication_settings WITH (UPDLOCK,HOLDLOCK) WHERE settings_id=1) <> 1 THROW 50002,'Expected one settings row',1;
 UPDATE dbo.authentication_settings SET ip_access_enabled=1, settings_version=settings_version+1 WHERE settings_id=1;
 DECLARE @before bigint=(SELECT settings_version FROM dbo.authentication_settings WHERE settings_id=1);
 UPDATE dbo.authentication_settings SET ip_access_enabled=0, settings_version=settings_version+1 WHERE settings_id=1 AND ip_access_enabled=1;
 IF @@ROWCOUNT<>1 THROW 50003,'Recovery update failed',1;
 IF NOT EXISTS(SELECT 1 FROM dbo.authentication_settings WHERE settings_id=1 AND ip_access_enabled=0 AND settings_version=@before+1) THROW 50004,'Recovery assertion failed',1;
 ROLLBACK;
 SELECT 'PASS - recovery UPDATE on isolated clone; rolled back' AS result;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
