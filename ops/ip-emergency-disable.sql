-- Execute only as authorized DBA against the intended database.
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF (SELECT COUNT(*) FROM authentication_settings WITH (UPDLOCK,HOLDLOCK) WHERE settings_id=1) <> 1
 THROW 50001, 'Expected exactly one settings row', 1;
UPDATE authentication_settings SET ip_access_enabled=0, settings_version=settings_version+1 WHERE settings_id=1 AND ip_access_enabled=1;
SELECT settings_id,ip_access_enabled,settings_version FROM authentication_settings WHERE settings_id=1;
COMMIT;
