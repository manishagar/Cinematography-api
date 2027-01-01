SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID('phase6_incident','U') IS NULL
CREATE TABLE phase6_incident(audit_id bigint NOT NULL PRIMARY KEY,case_status varchar(20) NOT NULL CHECK(case_status IN ('OPEN','IN_REVIEW','RESOLVED')),note nvarchar(1000) NOT NULL,updated_by nvarchar(50) NOT NULL,version int NOT NULL,updated_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME());
IF OBJECT_ID('phase6_incident_history','U') IS NULL
CREATE TABLE phase6_incident_history(audit_id bigint NOT NULL,version int NOT NULL,case_status varchar(20) NOT NULL,note nvarchar(1000) NOT NULL,actor nvarchar(50) NOT NULL,changed_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME(),PRIMARY KEY(audit_id,version));
COMMIT;
