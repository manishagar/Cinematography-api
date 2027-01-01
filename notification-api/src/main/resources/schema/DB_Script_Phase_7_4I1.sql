IF OBJECT_ID('phase7_queue','U') IS NULL
BEGIN
CREATE TABLE phase7_queue (
 queue_id bigint IDENTITY PRIMARY KEY, request_id uniqueidentifier NOT NULL UNIQUE,
 recipient nvarchar(254) NULL, subject nvarchar(200) NULL, body nvarchar(max) NULL,
 reply_to nvarchar(254) NULL, event_type varchar(50) NOT NULL,
 status varchar(30) NOT NULL DEFAULT 'PENDING', attempts int NOT NULL DEFAULT 0,
 due_at datetime2 NOT NULL, created_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME(),
 updated_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME(),
 CONSTRAINT CK_phase7_queue_status CHECK(status IN ('PENDING','SENDING','SMTP_ACCEPTED','SKIPPED','UNKNOWN','EXPIRED'))
);
CREATE INDEX IX_phase7_queue_due ON phase7_queue(status,due_at,queue_id);
END;
