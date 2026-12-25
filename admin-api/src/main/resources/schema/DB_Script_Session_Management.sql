USE [CinematographyDB];
GO

IF OBJECT_ID(N'user_sessions', N'U') IS NULL
BEGIN

    CREATE TABLE [user_sessions](
        [session_id] [varchar](36) NOT NULL,
        [user_id] [bigint] NOT NULL,
        [login_method] [varchar](20) NOT NULL,

        [session_status] [varchar](20) NOT NULL
            CONSTRAINT [DF_user_sessions_status]
            DEFAULT ('ACTIVE'),

        [ip_address] [varchar](45) NULL,
        [user_agent] [nvarchar](1000) NULL,

        [login_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_user_sessions_login_at]
            DEFAULT (SYSUTCDATETIME()),

        [last_activity_at] [datetime2](6) NOT NULL,
        [idle_expires_at] [datetime2](6) NOT NULL,
        [expires_at] [datetime2](6) NOT NULL,
        [logout_at] [datetime2](6) NULL,
        [revoked_at] [datetime2](6) NULL,
        [revocation_reason] [nvarchar](250) NULL,

        [created_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_user_sessions_created_at]
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,
        [modified_at] [datetime2](6) NULL,
        [modified_by] [varchar](50) NULL,

        CONSTRAINT [PK_user_sessions]
            PRIMARY KEY CLUSTERED ([session_id] ASC),

        CONSTRAINT [FK_user_sessions_users]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id]),

        CONSTRAINT [CK_user_sessions_login_method]
            CHECK ([login_method] IN (
                'PASSWORD',
                'EMAIL_OTP',
                'MOBILE_OTP',
                'PASSWORD_MFA'
            )),

        CONSTRAINT [CK_user_sessions_status]
            CHECK ([session_status] IN (
                'ACTIVE',
                'EXPIRED',
                'IDLE_TIMEOUT',
                'LOGGED_OUT',
                'REVOKED'
            )),

        CONSTRAINT [CK_user_sessions_expiry]
            CHECK ([expires_at] > [login_at]),

        CONSTRAINT [CK_user_sessions_activity]
            CHECK ([last_activity_at] >= [login_at]),

        CONSTRAINT [CK_user_sessions_idle_expiry]
            CHECK (
                [idle_expires_at] >= [last_activity_at]
                AND [idle_expires_at] <= [expires_at]
            )
    );

    PRINT 'user_sessions table created successfully.';

END;
GO

IF OBJECT_ID(N'refresh_tokens', N'U') IS NULL
BEGIN

    CREATE TABLE [refresh_tokens](
        [refresh_token_id] [bigint] IDENTITY(1,1) NOT NULL,
        [session_id] [varchar](36) NOT NULL,

        [token_hash] [varchar](64)
            COLLATE Latin1_General_100_BIN2 NOT NULL,

        [token_status] [varchar](20) NOT NULL
            CONSTRAINT [DF_refresh_tokens_status]
            DEFAULT ('ACTIVE'),

        [issued_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_refresh_tokens_issued_at]
            DEFAULT (SYSUTCDATETIME()),

        [expires_at] [datetime2](6) NOT NULL,
        [last_used_at] [datetime2](6) NULL,
        [revoked_at] [datetime2](6) NULL,
        [replaced_by_token_id] [bigint] NULL,
        [revocation_reason] [nvarchar](250) NULL,

        [created_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_refresh_tokens_created_at]
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,
        [modified_at] [datetime2](6) NULL,
        [modified_by] [varchar](50) NULL,

        CONSTRAINT [PK_refresh_tokens]
            PRIMARY KEY CLUSTERED ([refresh_token_id] ASC),

        CONSTRAINT [FK_refresh_tokens_user_sessions]
            FOREIGN KEY ([session_id])
            REFERENCES [user_sessions] ([session_id]),

        CONSTRAINT [FK_refresh_tokens_replaced_by]
            FOREIGN KEY ([replaced_by_token_id])
            REFERENCES [refresh_tokens] ([refresh_token_id]),

        CONSTRAINT [UQ_refresh_tokens_token_hash]
            UNIQUE NONCLUSTERED ([token_hash]),

        CONSTRAINT [CK_refresh_tokens_status]
            CHECK ([token_status] IN (
                'ACTIVE',
                'USED',
                'EXPIRED',
                'REVOKED'
            )),

        CONSTRAINT [CK_refresh_tokens_hash_length]
            CHECK (DATALENGTH([token_hash]) = 64),

        CONSTRAINT [CK_refresh_tokens_expiry]
            CHECK ([expires_at] > [issued_at])
    );

    PRINT 'refresh_tokens table created successfully.';

END;
GO

IF OBJECT_ID(N'user_session_audit', N'U') IS NULL
BEGIN

    CREATE TABLE [user_session_audit](
        [audit_id] [bigint] IDENTITY(1,1) NOT NULL,
        [session_id] [varchar](36) NULL,
        [user_id] [bigint] NULL,
        [username] [varchar](50) NULL,
        [login_method] [varchar](20) NULL,
        [action] [varchar](40) NOT NULL,
        [action_status] [varchar](20) NOT NULL,
        [ip_address] [varchar](45) NULL,
        [user_agent] [nvarchar](1000) NULL,
        [description] [nvarchar](500) NULL,

        [created_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_user_session_audit_created_at]
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,

        CONSTRAINT [PK_user_session_audit]
            PRIMARY KEY CLUSTERED ([audit_id] ASC),

        CONSTRAINT [FK_user_session_audit_sessions]
            FOREIGN KEY ([session_id])
            REFERENCES [user_sessions] ([session_id]),

        CONSTRAINT [FK_user_session_audit_users]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id]),

        CONSTRAINT [CK_user_session_audit_login_method]
            CHECK ([login_method] IN (
                'PASSWORD',
                'EMAIL_OTP',
                'MOBILE_OTP',
                'PASSWORD_MFA'
            )),

        CONSTRAINT [CK_user_session_audit_action_status]
            CHECK ([action_status] IN (
                'SUCCESS',
                'FAILED'
            )),

        CONSTRAINT [CK_user_session_audit_action]
            CHECK ([action] IN (
                'LOGIN_SUCCESS',
                'LOGIN_FAILED',
                'LOGOUT',
                'LOGOUT_ALL',
                'TOKEN_REFRESH',
                'TOKEN_REFRESH_FAILED',
                'SESSION_CREATED',
                'SESSION_EXPIRED',
                'SESSION_IDLE_TIMEOUT',
                'SESSION_CONTINUED',
                'SESSION_REVOKED',
                'SESSION_LIMIT_EXCEEDED',
                'REFRESH_TOKEN_REUSE',
                'PASSWORD_CHANGED'
            ))
    );

    PRINT 'user_session_audit table created successfully.';

END;
GO

IF OBJECT_ID(N'user_sessions', N'U') IS NOT NULL
BEGIN

    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_sessions_user_status'
        AND object_id = OBJECT_ID('user_sessions')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_sessions_user_status]
        ON [user_sessions] (
            [user_id],
            [session_status],
            [login_at] DESC
        );
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_sessions_expiry'
        AND object_id = OBJECT_ID('user_sessions')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_sessions_expiry]
        ON [user_sessions] (
            [session_status],
            [expires_at]
        );
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_sessions_idle_expiry'
        AND object_id = OBJECT_ID('user_sessions')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_sessions_idle_expiry]
        ON [user_sessions] (
            [session_status],
            [idle_expires_at]
        );
    END;

    PRINT 'user_sessions indexes verified.';

END
ELSE
BEGIN
    THROW 50001, 'user_sessions table does not exist.', 1;
END;
GO

IF OBJECT_ID(N'refresh_tokens', N'U') IS NOT NULL
BEGIN

    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'UX_refresh_tokens_active_session'
        AND object_id = OBJECT_ID('refresh_tokens')
    )
    BEGIN
        CREATE UNIQUE NONCLUSTERED INDEX
            [UX_refresh_tokens_active_session]
        ON [refresh_tokens] (
            [session_id]
        )
        WHERE [token_status] = 'ACTIVE';
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_refresh_tokens_session'
        AND object_id = OBJECT_ID('refresh_tokens')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_refresh_tokens_session]
        ON [refresh_tokens] (
            [session_id],
            [issued_at] DESC
        );
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_refresh_tokens_expiry'
        AND object_id = OBJECT_ID('refresh_tokens')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_refresh_tokens_expiry]
        ON [refresh_tokens] (
            [token_status],
            [expires_at]
        );
    END;

    PRINT 'refresh_tokens indexes verified.';

END
ELSE
BEGIN
    THROW 50002, 'refresh_tokens table does not exist.', 1;
END;
GO

IF OBJECT_ID(N'user_session_audit', N'U') IS NOT NULL
BEGIN

    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_session_audit_user'
        AND object_id = OBJECT_ID('user_session_audit')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_session_audit_user]
        ON [user_session_audit] (
            [user_id],
            [created_at] DESC
        );
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_session_audit_session'
        AND object_id = OBJECT_ID('user_session_audit')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_session_audit_session]
        ON [user_session_audit] (
            [session_id],
            [created_at] DESC
        );
    END;


    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IX_user_session_audit_created'
        AND object_id = OBJECT_ID('user_session_audit')
    )
    BEGIN
        CREATE NONCLUSTERED INDEX
            [IX_user_session_audit_created]
        ON [user_session_audit] (
            [created_at]
        );
    END;

    PRINT 'user_session_audit indexes verified.';

END
ELSE
BEGIN
    THROW 50003, 'user_session_audit table does not exist.', 1;
END;
GO