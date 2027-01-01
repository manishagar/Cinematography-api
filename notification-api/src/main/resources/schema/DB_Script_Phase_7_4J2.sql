SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('phase7_template','version_no') IS NULL
 ALTER TABLE phase7_template ADD version_no BIGINT NOT NULL CONSTRAINT DF_phase7_template_version DEFAULT 1;
IF OBJECT_ID('phase7_template_version','U') IS NULL
 CREATE TABLE phase7_template_version(template_code varchar(50) NOT NULL, version_no bigint NOT NULL, subject nvarchar(200) NOT NULL, body nvarchar(4000) NOT NULL, actor_id bigint NULL, created_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME(), PRIMARY KEY(template_code,version_no));
EXEC(N'INSERT INTO phase7_template_version(template_code,version_no,subject,body) SELECT t.template_code,t.version_no,t.subject,t.body FROM phase7_template t WHERE NOT EXISTS(SELECT 1 FROM phase7_template_version v WHERE v.template_code=t.template_code AND v.version_no=t.version_no)');
COMMIT;
