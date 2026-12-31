-- Read-only prerequisite check. Does not certify actual recovery.
USE CinematographyDB;
SELECT settings_id, ip_access_enabled, ip_access_mode, settings_version
FROM dbo.authentication_settings WHERE settings_id=1;
IF (SELECT COUNT(*) FROM dbo.authentication_settings WHERE settings_id=1 AND ip_access_enabled=0) <> 1
 THROW 50001, 'Expected disabled policy before diagnostic testing', 1;
