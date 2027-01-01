IF OBJECT_ID('phase7_management_audit','U') IS NULL
CREATE TABLE phase7_management_audit(audit_id bigint IDENTITY PRIMARY KEY, action_type varchar(20) NOT NULL, object_code varchar(50) NOT NULL, actor_id bigint NULL, created_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME());
