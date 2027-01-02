-- Read-only diagnostics; do not automatically change existing scheduled jobs.
SELECT SYSUTCDATETIME() AS utc_now, SYSDATETIMEOFFSET() AS server_now;
SELECT queue_id,status,attempts,due_at,updated_at,DATEDIFF(minute,updated_at,due_at) AS offset_minutes FROM dbo.phase7_queue ORDER BY queue_id DESC;
