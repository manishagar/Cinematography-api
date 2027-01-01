SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('phase6_incident','assigned_to') IS NULL ALTER TABLE phase6_incident ADD assigned_to nvarchar(50) NULL;
IF COL_LENGTH('phase6_incident','priority') IS NULL ALTER TABLE phase6_incident ADD priority varchar(10) NOT NULL DEFAULT 'MEDIUM';
IF COL_LENGTH('phase6_incident_history','assigned_to') IS NULL ALTER TABLE phase6_incident_history ADD assigned_to nvarchar(50) NULL;
IF COL_LENGTH('phase6_incident_history','priority') IS NULL ALTER TABLE phase6_incident_history ADD priority varchar(10) NOT NULL DEFAULT 'MEDIUM';
COMMIT;
