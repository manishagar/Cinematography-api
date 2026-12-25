IF OBJECT_ID('user_mfa_enrollment','U') IS NULL
BEGIN
 CREATE TABLE user_mfa_enrollment (
 user_id bigint NOT NULL PRIMARY KEY REFERENCES users(user_id),
 session_id varchar(36) NOT NULL,
 secret_cipher varchar(256) NOT NULL,
 expires_at datetime2 NOT NULL,
 attempts int NOT NULL DEFAULT 0,
 max_attempts int NOT NULL CHECK(max_attempts BETWEEN 3 AND 10),
 verified_at datetime2 NULL,
 last_step bigint NULL
 );
END;
