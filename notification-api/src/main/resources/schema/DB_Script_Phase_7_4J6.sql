SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID(N'phase7_queue',N'U') IS NULL THROW 50001,'Queue migration required',1;
IF OBJECT_ID(N'phase7_request_ledger',N'U') IS NULL
 CREATE TABLE phase7_request_ledger(request_id uniqueidentifier NOT NULL PRIMARY KEY, created_at datetime2 NOT NULL DEFAULT SYSUTCDATETIME());
INSERT INTO phase7_request_ledger(request_id)
SELECT q.request_id FROM phase7_queue q WITH (TABLOCKX,HOLDLOCK)
WHERE NOT EXISTS (SELECT 1 FROM phase7_request_ledger l WHERE l.request_id=q.request_id);
COMMIT;
