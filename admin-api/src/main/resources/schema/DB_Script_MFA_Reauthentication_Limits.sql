IF OBJECT_ID(N'user_mfa_reauth_limits', N'U') IS NULL
BEGIN
 CREATE TABLE user_mfa_reauth_limits (
  user_id bigint NOT NULL PRIMARY KEY,
  attempts int NOT NULL CHECK (attempts >= 0),
  window_start datetime2(6) NOT NULL
 );
END;
