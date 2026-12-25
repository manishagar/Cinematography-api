IF OBJECT_ID(N'account_security_actions',N'U') IS NULL
CREATE TABLE account_security_actions(action_id bigint IDENTITY PRIMARY KEY,target_user_id bigint NOT NULL REFERENCES users(user_id),actor_user_id bigint NOT NULL REFERENCES users(user_id),action varchar(30) NOT NULL,reason nvarchar(500) NOT NULL,created_at datetime2(6) NOT NULL DEFAULT SYSUTCDATETIME());
