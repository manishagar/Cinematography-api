-- Run in CinematographyDB after existing session migration.
IF OBJECT_ID('user_session_audit','U') IS NULL THROW 50001,'Session audit table missing',1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('user_session_audit') AND name='IX_phase6_audit_time')
 CREATE INDEX IX_phase6_audit_time ON user_session_audit(created_at DESC,audit_id DESC) INCLUDE(username,action,action_status,login_method,ip_address);
