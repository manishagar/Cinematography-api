CREATE SEQUENCE [user_id_seq] 
 AS [bigint]
 START WITH 1
 INCREMENT BY 1
 MINVALUE -9223372036854775808
 MAXVALUE 9223372036854775807
 CACHE 
GO

CREATE TABLE [users](
	[user_id] [bigint] NOT NULL,
	[username] [varchar] (50) NOT NULL,
	[password] [varchar] (50) NOT NULL,
	[name] [varchar] (20) NOT NULL,
	[surname] [varchar] (20) NOT NULL,
	[gender] [varchar] (10) NOT NULL,
	[status] [varchar] (10) NOT NULL,
	[expiry] [datetime2] (6) NOT NULL,
	[login_dt] [datetime2] (6) NULL,
	[creation_dt] [datetime2] (6) NOT NULL,
	[updated_dt] [datetime2] (6) NULL,
	[phone] [varchar] (20) NULL,
	[email] [varchar] (50) NULL,
	[address_one] [varchar] (50) NOT NULL,
	[address_two] [varchar] (50) NULL,
	[address_three] [varchar] (50) NULL,
	[city] [varchar] (20) NULL,
	[country] [varchar] (10) NULL,
	[zip_code] [varchar] (20) NULL,
	[role_id] [bigint] NOT NULL,
	[hash] [varchar] (128) NOT NULL,
	[salt] [varchar] (100) NULL,
	[logout_dt] [datetime2] (6) NULL,
	[created_by] [varchar] (50) NOT NULL,
	[modified_by] [varchar] (50) NULL,
    CONSTRAINT PK_users primary key(user_id))
GO

INSERT INTO [users]
( [user_id],
    [username],
    [password],
    [name],
    [surname],
    [gender],
    [status],
    [expiry],
    [login_dt],
    [creation_dt],
    [updated_dt],
    [phone],
    [email],
    [address_one],
    [address_two],
    [address_three],
    [city],
    [country],
    [zip_code],
    [role_id],
    [hash],
    [salt],
    [logout_dt],
    [created_by],
    [modified_by]
)
VALUES
(
     1,
    'shreevani',                              -- username
    'cVU+dGxyTB73ES9MoeLzGDgbtYZGuH4z8lOqWsUhnJE=',                             -- password
    'Anant',                              -- name
    'Agarwal',                               -- surname
    'MALE',                               -- gender
    'ACTIVE',                             -- status
    DATEADD(DAY, 90, SYSUTCDATETIME()),     -- expiry
    NULL,                                 -- login_dt
    SYSUTCDATETIME(),                     -- creation_dt
    NULL,                                 -- updated_dt
    '9654607983',                         -- phone
    'manishag2006@gmail.com',                  -- email
    'Address Line 1',                     -- address_one
    NULL,                                 -- address_two
    NULL,                                 -- address_three
    'Gurugram',                           -- city
    'INDIA',                              -- country
    '122001',                             -- zip_code
    1,                                   -- role_id
    'YkR1ABaNcK+bTqu/BQDXdHqBS9Uo1ldcTzb/JsqBxxc=',       -- hash
    'wzebxmci9caz3lyy9sdllj9l5ipsxc',                -- salt
    NULL,                                 -- logout_dt
    'SYSTEM',                             -- created_by
    NULL                                  -- modified_by
);
GO

ALTER TABLE users
ADD password_changed_dt DATETIME2(6) NULL,

    expiry_15_days_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_15_days DEFAULT (0),

    expiry_7_days_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_7_days DEFAULT (0),

    expiry_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_email DEFAULT (0);
GO


UPDATE users
SET expiry = DATEADD(DAY, 90, SYSUTCDATETIME()),
    expiry_15_days_email_sent = 0,
    expiry_7_days_email_sent = 0,
    expiry_email_sent = 0
WHERE status = 'ACTIVE';
GO

CREATE SEQUENCE [banner_id_seq] 
 AS [bigint]
 START WITH 1
 INCREMENT BY 1
 MINVALUE -9223372036854775808
 MAXVALUE 9223372036854775807
 CACHE 
GO
-- Run in your application database
CREATE TABLE [Banners](
    [banner_id] [bigint]  NOT NULL,
    [banner_type] [varchar](5) NOT NULL,
    [title] [nvarchar](200) NOT NULL,
    [subtitle] [nvarchar](1000) NULL,
    [alt_text] [nvarchar](250) NULL,
    [background_color] [char](7) NULL,
    [text_color] [char](7) NULL,
    [starts_at] [datetime2](6) NULL,
    [ends_at] [datetime2](6) NULL,
    [active] [bit] NOT NULL DEFAULT (1),
    [created_at] [datetime2](6) NOT NULL DEFAULT SYSUTCDATETIME(),
    [created_by] [varchar](50) NOT NULL,
    [modified_at] [datetime2](6) NULL,
    [modified_by] [varchar](50) NULL,

    CONSTRAINT PK_Banners PRIMARY KEY(banner_id),

    CONSTRAINT CK_Banners_Type
        CHECK (banner_type IN ('TEXT', 'IMAGE')),

    CONSTRAINT CK_Banners_Title
        CHECK (LEN(LTRIM(RTRIM(title))) > 0),

    CONSTRAINT CK_Banners_TypeFields
        CHECK (
            (
                banner_type = 'TEXT'
                AND background_color IS NOT NULL
                AND text_color IS NOT NULL
                AND alt_text IS NULL
            )
            OR
            (
                banner_type = 'IMAGE'
                AND background_color IS NULL
                AND text_color IS NULL
            )
        ),

    CONSTRAINT CK_Banners_Schedule
        CHECK (
            starts_at IS NULL
            OR ends_at IS NULL
            OR ends_at > starts_at
        ),

    CONSTRAINT CK_Banners_Modified
        CHECK (
            (
                modified_by IS NULL
                AND modified_at IS NULL
            )
            OR
            (
                modified_by IS NOT NULL
                AND modified_at IS NOT NULL
                AND modified_at >= created_at
            )
        )
)
GO

USE [CinematographyDB];
GO
IF COL_LENGTH('Banners','file_name') IS NULL ALTER TABLE Banners ADD file_name varchar(255) NULL;
IF COL_LENGTH('Banners','file_path') IS NULL ALTER TABLE Banners ADD file_path varchar(1000) NULL;
IF COL_LENGTH('Banners','file_size') IS NULL ALTER TABLE Banners ADD file_size bigint NULL;
IF COL_LENGTH('Banners','content_type') IS NULL ALTER TABLE Banners ADD content_type varchar(100) NULL;
GO
-- Back up first. Run migration separately if legacy image records exist.
IF OBJECT_ID('Banner_Images','U') IS NOT NULL
EXEC(N';WITH I AS (SELECT *, ROW_NUMBER() OVER(PARTITION BY banner_id ORDER BY image_id DESC) rn FROM Banner_Images WHERE status=1) UPDATE B SET file_name=I.file_name,file_path=I.file_path,file_size=I.file_size,content_type=I.content_type FROM Banners B JOIN I ON B.banner_id=I.banner_id WHERE B.banner_type=''IMAGE'' AND I.rn=1 AND B.file_path IS NULL');
GO

USE [CinematographyDB];
GO

IF COL_LENGTH('users', 'email_verified') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [email_verified] [bit] NOT NULL
        CONSTRAINT [DF_users_email_verified] DEFAULT (0);
END;
GO

IF COL_LENGTH('users', 'mobile_verified') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [mobile_verified] [bit] NOT NULL
        CONSTRAINT [DF_users_mobile_verified] DEFAULT (0);
END;
GO

IF COL_LENGTH('users', 'email_verified_at') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [email_verified_at] [datetime2](6) NULL;
END;
GO

IF COL_LENGTH('users', 'mobile_verified_at') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [mobile_verified_at] [datetime2](6) NULL;
END;
GO

IF COL_LENGTH('users', 'otp_login_enabled') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [otp_login_enabled] [bit] NOT NULL
        CONSTRAINT [DF_users_otp_login_enabled] DEFAULT (0);
END;
GO

IF COL_LENGTH('users', 'password_login_enabled') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [password_login_enabled] [bit] NOT NULL
        CONSTRAINT [DF_users_password_login_enabled] DEFAULT (1);
END;
GO

IF COL_LENGTH('users', 'last_login_method') IS NULL
BEGIN
    ALTER TABLE [users]
    ADD [last_login_method] [varchar](20) NULL;
END;
GO

USE [CinematographyDB];
GO

IF OBJECT_ID(N'user_login_otp', N'U') IS NULL
BEGIN

    CREATE TABLE [user_login_otp] (

        [otp_id] [bigint] IDENTITY(1,1) NOT NULL,

        [challenge_id] [varchar](36) NOT NULL,

        [user_id] [bigint] NOT NULL,

        [otp_hash] [varchar](64) NOT NULL,

        [otp_channel] [varchar](10) NOT NULL,

        [otp_purpose] [varchar](30) NOT NULL,

        [destination_hash] [varchar](64) NOT NULL,

        [otp_status] [varchar](20) NOT NULL
            DEFAULT ('PENDING'),

        [attempt_count] [int] NOT NULL
            DEFAULT (0),

        [max_attempts] [int] NOT NULL
            DEFAULT (5),

        [expires_at] [datetime2](6) NOT NULL,

        [sent_at] [datetime2](6) NULL,

        [verified_at] [datetime2](6) NULL,

        [consumed_at] [datetime2](6) NULL,

        [created_at] [datetime2](6) NOT NULL
            DEFAULT (SYSUTCDATETIME()),

        [created_by] [varchar](50) NOT NULL,

        [modified_at] [datetime2](6) NULL,

        [modified_by] [varchar](50) NULL,

        CONSTRAINT [PK_user_login_otp]
            PRIMARY KEY CLUSTERED ([otp_id]),

        CONSTRAINT [UQ_user_login_otp_challenge]
            UNIQUE ([challenge_id]),

        CONSTRAINT [FK_user_login_otp_users]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id]),

        CONSTRAINT [CK_user_login_otp_channel]
            CHECK ([otp_channel] IN ('EMAIL', 'MOBILE')),

        CONSTRAINT [CK_user_login_otp_purpose]
            CHECK ([otp_purpose] IN (
                'LOGIN',
                'EMAIL_VERIFICATION',
                'MOBILE_VERIFICATION'
            )),

        CONSTRAINT [CK_user_login_otp_status]
            CHECK ([otp_status] IN (
                'PENDING',
                'SENT',
                'VERIFIED',
                'CONSUMED',
                'EXPIRED',
                'BLOCKED',
                'CANCELLED',
                'FAILED'
            )),

        CONSTRAINT [CK_user_login_otp_attempts]
            CHECK (
                [attempt_count] >= 0
                AND [max_attempts] > 0
                AND [attempt_count] <= [max_attempts]
            )
    );

END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_user_login_otp_user'
    AND object_id = OBJECT_ID('user_login_otp')
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_user_login_otp_user]
    ON [user_login_otp] (
        [user_id],
        [otp_purpose],
        [created_at] DESC
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_user_login_otp_expiry'
    AND object_id = OBJECT_ID('user_login_otp')
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_user_login_otp_expiry]
    ON [user_login_otp] (
        [otp_status],
        [expires_at]
    );
END;
GO

USE [CinematographyDB];
GO

ALTER TABLE [users]
ALTER COLUMN [username] [varchar](50) NOT NULL;
GO

ALTER TABLE [users]
ALTER COLUMN [hash] [varchar](128) NOT NULL;
GO


USE [CinematographyDB];
GO

CREATE TABLE [otp_rate_limits](
    [rate_limit_id] [bigint] IDENTITY(1,1) NOT NULL,
    [limit_type] [varchar](30) NOT NULL,
    [key_hash] [varchar](64) NOT NULL,
    [request_count] [int] NOT NULL,
    [window_start] [datetime2](6) NOT NULL,
    [expires_at] [datetime2](6) NOT NULL,
    [created_at] [datetime2](6) NOT NULL,
    [created_by] [varchar](50) NOT NULL,
    [modified_at] [datetime2](6) NULL,
    [modified_by] [varchar](50) NULL,

    CONSTRAINT [PK_otp_rate_limits]
        PRIMARY KEY CLUSTERED ([rate_limit_id]),

    CONSTRAINT [UQ_otp_rate_limits_type_key]
        UNIQUE ([limit_type], [key_hash]),

    CONSTRAINT [CK_otp_rate_limits_count]
        CHECK ([request_count] >= 0),

    CONSTRAINT [CK_otp_rate_limits_expiry]
        CHECK ([expires_at] > [window_start]),

    CONSTRAINT [CK_otp_rate_limits_type]
        CHECK ([limit_type] IN (
            'IP_SEND',
            'IP_VERIFY',
            'DESTINATION_SEND'
        ))
);
GO

ALTER TABLE [otp_rate_limits]
ADD CONSTRAINT [DF_otp_rate_limits_count]
DEFAULT (0) FOR [request_count];
GO

ALTER TABLE [otp_rate_limits]
ADD CONSTRAINT [DF_otp_rate_limits_created_at]
DEFAULT (SYSUTCDATETIME()) FOR [created_at];
GO

CREATE NONCLUSTERED INDEX [IX_otp_rate_limits_expires_at]
ON [otp_rate_limits] ([expires_at]);
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('user_security_settings', 'U') IS NULL
    BEGIN

        CREATE TABLE [user_security_settings] (
            [user_id] [bigint] NOT NULL,

            [login_notifications] [bit] NOT NULL
                CONSTRAINT [DF_security_login_notifications]
                DEFAULT (1),

            [reauth_failures] [int] NOT NULL
                CONSTRAINT [DF_security_reauth_failures]
                DEFAULT (0),

            [reauth_locked_until] [datetime2](6) NULL,

            [created_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_security_created_at]
                DEFAULT (SYSUTCDATETIME()),

            [created_by] [varchar](50) NOT NULL,

            [modified_at] [datetime2](6) NULL,

            [modified_by] [varchar](50) NULL,

            CONSTRAINT [PK_user_security_settings]
                PRIMARY KEY CLUSTERED ([user_id]),

            CONSTRAINT [FK_sv_security_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id]),

            CONSTRAINT [CK_security_reauth_failures]
                CHECK ([reauth_failures] >= 0)
        );

    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    -- Increase password length to support Argon2id
    ALTER TABLE [users]
    ALTER COLUMN [password] [varchar](255) NOT NULL;

    -- Password algorithm
    IF COL_LENGTH('password_algorithm') IS NULL
    BEGIN
        ALTER TABLE [users]
        ADD [password_algorithm] [varchar](30) NOT NULL
            CONSTRAINT [DF_users_password_algorithm]
            DEFAULT ('LEGACY_PBKDF2');
    END;

    -- Failed login attempts
    IF COL_LENGTH('failed_login_attempts') IS NULL
    BEGIN
        ALTER TABLE [users]
        ADD [failed_login_attempts] [int] NOT NULL
            CONSTRAINT [DF_users_failed_login_attempts]
            DEFAULT (0),

            CONSTRAINT [CK_users_failed_login_attempts]
            CHECK ([failed_login_attempts] >= 0);
    END;

    -- Last failed login timestamp
    IF COL_LENGTH('last_failed_login_at') IS NULL
    BEGIN
        ALTER TABLE [users]
        ADD [last_failed_login_at] [datetime2](6) NULL;
    END;

    -- Account locked until
    IF COL_LENGTH('account_locked_until') IS NULL
    BEGIN
        ALTER TABLE [users]
        ADD [account_locked_until] [datetime2](6) NULL;
    END;

    -- Password migration timestamp
    IF COL_LENGTH('password_migrated_at') IS NULL
    BEGIN
        ALTER TABLE [users]
        ADD [password_migrated_at] [datetime2](6) NULL;
    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('password_login_rate', 'U') IS NULL
    BEGIN

        CREATE TABLE [password_login_rate] (

            [bucket] [varchar](80) NOT NULL,

            [window_start] [datetime2](6) NOT NULL,

            [attempts] [int] NOT NULL,

            CONSTRAINT [PK_password_login_rate]
                PRIMARY KEY CLUSTERED ([bucket]),

            CONSTRAINT [CK_password_login_rate_attempts]
                CHECK ([attempts] >= 0)

        );

    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE [name] = 'IX_password_login_rate_window_start'
      AND [object_id] = OBJECT_ID('password_login_rate')
)
BEGIN

    CREATE NONCLUSTERED INDEX
        [IX_password_login_rate_window_start]
    ON [password_login_rate] (
        [window_start]
    );

END;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('user_password_history', 'U') IS NULL
    BEGIN

        CREATE TABLE [user_password_history] (

            [history_id] [bigint] IDENTITY(1,1) NOT NULL,

            [user_id] [bigint] NOT NULL,

            [password_hash] [varchar](255) NOT NULL,

            [password_algorithm] [varchar](30) NOT NULL,

            [created_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_password_history_created_at]
                DEFAULT (SYSUTCDATETIME()),

            CONSTRAINT [PK_user_password_history]
                PRIMARY KEY CLUSTERED ([history_id]),

            CONSTRAINT [FK_password_history_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id]),

            CONSTRAINT [CK_password_history_algorithm]
                CHECK ([password_algorithm] IN (
                    'LEGACY_PBKDF2',
                    'ARGON2ID'
                ))

        );

    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('password_reset_tokens', 'U') IS NULL
    BEGIN

        CREATE TABLE [password_reset_tokens] (

            [challenge_id] [varchar](36) NOT NULL,

            [user_id] [bigint] NOT NULL,

            [email] [varchar](254) NOT NULL,

            [otp_hash] [varchar](64) NOT NULL,

            [token_hash] [varchar](64) NULL,

            [attempts] [int] NOT NULL
                CONSTRAINT [DF_password_reset_attempts]
                DEFAULT (0),

            [reset_status] [varchar](12) NOT NULL,

            [created_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_password_reset_created_at]
                DEFAULT (SYSUTCDATETIME()),

            [expires_at] [datetime2](6) NOT NULL,

            CONSTRAINT [PK_password_reset_tokens]
                PRIMARY KEY CLUSTERED ([challenge_id]),

            CONSTRAINT [FK_password_reset_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id]),

            CONSTRAINT [CK_password_reset_attempts]
                CHECK ([attempts] BETWEEN 0 AND 5),

            CONSTRAINT [CK_password_reset_status]
                CHECK ([reset_status] IN (
                    'PENDING',
                    'VERIFIED',
                    'CONSUMED',
                    'CANCELLED'
                ))

        );

    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE [object_id] =
        OBJECT_ID('user_password_history')
    AND [name] = 'IX_password_history_user'
)
BEGIN

    CREATE NONCLUSTERED INDEX [IX_password_history_user]
    ON [user_password_history] (
        [user_id],
        [history_id] DESC
    );

END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE [object_id] =
        OBJECT_ID('password_reset_tokens')
    AND [name] = 'IX_reset_user'
)
BEGIN

    CREATE NONCLUSTERED INDEX [IX_reset_user]
    ON [password_reset_tokens] (
        [user_id],
        [reset_status]
    );

END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE [object_id] =
        OBJECT_ID('password_reset_tokens')
    AND [name] = 'IX_password_reset_expires_at'
)
BEGIN

    CREATE NONCLUSTERED INDEX
        [IX_password_reset_expires_at]
    ON [password_reset_tokens] (
        [expires_at]
    );

END;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    -- Verify existing OTP and Package 2 migrations
    IF COL_LENGTH('users', 'email_verified_at') IS NULL
        OR COL_LENGTH('users', 'password_algorithm') IS NULL
    BEGIN

        THROW 50001,
            'Apply existing OTP and Package 2 migrations first',
            1;

    END;

    -- Verify duplicate active email addresses
    IF EXISTS (
        SELECT 1
        FROM [users]
        WHERE [status] = 'ACTIVE'
            AND [email] IS NOT NULL
        GROUP BY LOWER(LTRIM(RTRIM([email])))
        HAVING COUNT(*) > 1
    )
    BEGIN

        THROW 50002,
            'Resolve duplicate active email addresses first',
            1;

    END;

    -- Create email change request table
    IF OBJECT_ID(
        'user_email_change_requests', 'U'
    ) IS NULL
    BEGIN

        CREATE TABLE [user_email_change_requests] (

            [request_id] [bigint] IDENTITY(1,1) NOT NULL,

            [challenge_id] [varchar](36) NOT NULL,

            [user_id] [bigint] NOT NULL,

            [old_email] [varchar](254) NOT NULL,

            [new_email] [varchar](254) NOT NULL,

            [otp_hash] [varchar](64) NOT NULL,

            [attempt_count] [int] NOT NULL
                CONSTRAINT [DF_email_change_attempt_count]
                DEFAULT (0),

            [max_attempts] [int] NOT NULL
                CONSTRAINT [DF_email_change_max_attempts]
                DEFAULT (5),

            [request_status] [varchar](20) NOT NULL
                CONSTRAINT [DF_email_change_status]
                DEFAULT ('PENDING'),

            [created_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_email_change_created_at]
                DEFAULT (SYSUTCDATETIME()),

            [sent_at] [datetime2](6) NULL,

            [expires_at] [datetime2](6) NOT NULL,

            [verified_at] [datetime2](6) NULL,

            [completed_at] [datetime2](6) NULL,

            [cancelled_at] [datetime2](6) NULL,

            [created_by] [varchar](50) NOT NULL,

            [modified_at] [datetime2](6) NULL,

            [modified_by] [varchar](50) NULL,

            CONSTRAINT [PK_email_change]
                PRIMARY KEY CLUSTERED ([request_id]),

            CONSTRAINT [UQ_email_change_challenge]
                UNIQUE ([challenge_id]),

            CONSTRAINT [FK_email_change_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id]),

            CONSTRAINT [CK_email_change_status]
                CHECK ([request_status] IN (
                    'PENDING',
                    'SENT',
                    'VERIFIED',
                    'COMPLETED',
                    'EXPIRED',
                    'BLOCKED',
                    'CANCELLED',
                    'FAILED'
                )),

            CONSTRAINT [CK_email_change_attempts]
                CHECK (
                    [attempt_count] >= 0
                    AND [attempt_count] <= [max_attempts]
                    AND [max_attempts] > 0
                )

        );

    END;

    -- Create user and status index
    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE [object_id] =
            OBJECT_ID('user_email_change_requests')
        AND [name] = 'IX_email_change_user_status'
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_email_change_user_status]
        ON [user_email_change_requests] (
            [user_id],
            [request_status],
            [created_at]
        );

    END;

    -- Create expiration index
    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE [object_id] =
            OBJECT_ID('user_email_change_requests')
        AND [name] = 'IX_email_change_expires_at'
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_email_change_expires_at]
        ON [user_email_change_requests] (
            [expires_at]
        );

    END;

    COMMIT TRANSACTION;

    PRINT 'Package 4 database migration completed successfully.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
    BEGIN
        ROLLBACK TRANSACTION;
    END;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('user_login_devices', 'U') IS NULL
    BEGIN

        CREATE TABLE [user_login_devices] (

            [user_id] [bigint] NOT NULL,

            [device_hash] [char](64) NOT NULL,

            [first_seen_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_login_devices_first_seen]
                DEFAULT (SYSUTCDATETIME()),

            [last_seen_at] [datetime2](6) NOT NULL
                CONSTRAINT [DF_login_devices_last_seen]
                DEFAULT (SYSUTCDATETIME()),

            CONSTRAINT [PK_login_devices]
                PRIMARY KEY CLUSTERED (
                    [user_id],
                    [device_hash]
                ),

            CONSTRAINT [FK_login_devices_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id])

        );

    END;

    COMMIT TRANSACTION;

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

IF OBJECT_ID('user_mfa', 'U') IS NULL
BEGIN

    CREATE TABLE [user_mfa] (

        [user_id] [bigint] NOT NULL,

        [secret_cipher] [varchar](256) NOT NULL,

        [enabled] [bit] NOT NULL
            CONSTRAINT [DF_user_mfa_enabled]
            DEFAULT (0),

        [last_step] [bigint] NOT NULL
            CONSTRAINT [DF_user_mfa_last_step]
            DEFAULT (-1),

        [created_at] [datetime2](6) NOT NULL
            CONSTRAINT [DF_user_mfa_created_at]
            DEFAULT (SYSUTCDATETIME()),

        CONSTRAINT [PK_user_mfa]
            PRIMARY KEY CLUSTERED ([user_id]),

        CONSTRAINT [FK_user_mfa_user]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id])

    );

END;
GO

IF OBJECT_ID('user_mfa_recovery_codes', 'U') IS NULL
BEGIN

    CREATE TABLE [user_mfa_recovery_codes] (

        [user_id] [bigint] NOT NULL,

        [code_hash] [char](64) NOT NULL,

        [used_at] [datetime2](6) NULL,

        CONSTRAINT [PK_mfa_recovery]
            PRIMARY KEY CLUSTERED (
                [user_id],
                [code_hash]
            ),

        CONSTRAINT [FK_mfa_recovery_user]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id])

    );

END;
GO

IF OBJECT_ID('user_mfa_challenges', 'U') IS NULL
BEGIN

    CREATE TABLE [user_mfa_challenges] (

        [challenge_hash] [char](64) NOT NULL,

        [user_id] [bigint] NOT NULL,

        [login_method] [varchar](20) NOT NULL,

        [expires_at] [datetime2](6) NOT NULL,

        [attempts] [int] NOT NULL
            CONSTRAINT [DF_mfa_challenge_attempts]
            DEFAULT (0),

        [consumed] [bit] NOT NULL
            CONSTRAINT [DF_mfa_challenge_consumed]
            DEFAULT (0),

        CONSTRAINT [PK_user_mfa_challenges]
            PRIMARY KEY CLUSTERED ([challenge_hash]),

        CONSTRAINT [FK_mfa_challenge_user]
            FOREIGN KEY ([user_id])
            REFERENCES [users] ([user_id]),

        CONSTRAINT [CK_mfa_challenge_attempts]
            CHECK ([attempts] BETWEEN 0 AND 5)

    );

END;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID(
        'user_security_alert_cooldown', 'U'
    ) IS NULL
    BEGIN

        CREATE TABLE [user_security_alert_cooldown] (

            [user_id] [bigint] NOT NULL,

            [alert_type] [varchar](30) NOT NULL,

            [last_alert_at] [datetime2](6) NOT NULL,

            CONSTRAINT [PK_security_alert_cooldown]
                PRIMARY KEY CLUSTERED (
                    [user_id],
                    [alert_type]
                ),

            CONSTRAINT [FK_security_alert_user]
                FOREIGN KEY ([user_id])
                REFERENCES [users] ([user_id]),

            CONSTRAINT [CK_security_alert_type]
                CHECK ([alert_type] IN (
                    'PASSWORD_LOCKED',
                    'OTP_BLOCKED'
                ))

        );

    END;

    IF OBJECT_ID(
        'captcha_attempt_window', 'U'
    ) IS NULL
    BEGIN

        CREATE TABLE [captcha_attempt_window] (

            [bucket] [char](64) NOT NULL,

            [window_start] [datetime2](6) NOT NULL,

            [attempts] [int] NOT NULL,

            CONSTRAINT [PK_captcha_attempt_window]
                PRIMARY KEY CLUSTERED ([bucket]),

            CONSTRAINT [CK_captcha_attempts]
                CHECK ([attempts] >= 0)

        );

    END;

    COMMIT TRANSACTION;

    PRINT 'Package 5 migration completed successfully.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
    BEGIN
        ROLLBACK TRANSACTION;
    END;

    THROW;

END CATCH;
GO

USE [CinematographyDB];
GO

SET XACT_ABORT ON;

BEGIN TRY

    BEGIN TRANSACTION;

    IF OBJECT_ID('user_sessions', 'U') IS NULL
        OR OBJECT_ID('refresh_tokens', 'U') IS NULL
        OR OBJECT_ID('user_session_audit', 'U') IS NULL
    BEGIN

        THROW 50001,
            'Apply existing session migrations first',
            1;

    END;

    -- Session cleanup index
    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE [object_id] =
            OBJECT_ID('user_sessions')
        AND [name] = 'IX_p7_session_cleanup'
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_p7_session_cleanup]
        ON [user_sessions] (
            [session_status],
            [expires_at],
            [idle_expires_at]
        )
        INCLUDE (
            [session_id],
            [user_id]
        );

    END;

    -- User session audit index
    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE [object_id] =
            OBJECT_ID('user_session_audit')
        AND [name] = 'IX_p7_user_audit'
    )
    BEGIN

        CREATE NONCLUSTERED INDEX
            [IX_p7_user_audit]
        ON [user_session_audit] (
            [user_id],
            [created_at] DESC
        );

    END;

    COMMIT TRANSACTION;

    PRINT 'Package 7 migration completed successfully.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
    BEGIN
        ROLLBACK TRANSACTION;
    END;

    THROW;

END CATCH;
GO

USE CinematographyDB;

ALTER TABLE users
ALTER COLUMN [password] VARCHAR(255) NOT NULL;

ALTER TABLE users
ALTER COLUMN [hash] VARCHAR(255) NULL;

ALTER TABLE user_password_history
ALTER COLUMN password_hash VARCHAR(255) NOT NULL;