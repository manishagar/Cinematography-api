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

USE [CinematographyDB];
GO
SET XACT_ABORT ON;
GO
BEGIN TRY
    BEGIN TRANSACTION;
    IF OBJECT_ID(N'users', N'U') IS NULL
        THROW 50010, 'Existing users table not found.', 1;

    IF COL_LENGTH(N'users', 'admin_locked') IS NULL
        ALTER TABLE [users] ADD [admin_locked] bit NOT NULL
            CONSTRAINT [DF_users_admin_locked] DEFAULT (0) WITH VALUES;
    IF COL_LENGTH(N'users', 'admin_locked_at') IS NULL
        ALTER TABLE [users] ADD [admin_locked_at] datetime2(6) NULL;
    IF COL_LENGTH(N'users', 'admin_locked_by') IS NULL
        ALTER TABLE [users] ADD [admin_locked_by] bigint NULL;
    IF COL_LENGTH(N'users', 'admin_lock_reason') IS NULL
        ALTER TABLE [users] ADD [admin_lock_reason] nvarchar(500) NULL;
    IF COL_LENGTH(N'users', 'force_password_change') IS NULL
        ALTER TABLE [users] ADD [force_password_change] bit NOT NULL
            CONSTRAINT [DF_users_force_password_change] DEFAULT (0) WITH VALUES;
    IF COL_LENGTH(N'users', 'force_password_change_at') IS NULL
        ALTER TABLE [users] ADD [force_password_change_at] datetime2(6) NULL;
    IF COL_LENGTH(N'users', 'force_password_change_by') IS NULL
        ALTER TABLE [users] ADD [force_password_change_by] bigint NULL;

    -- Validate metadata, including columns that existed before this migration.
    IF EXISTS (
        SELECT 1 FROM (VALUES
            ('admin_locked', 'bit', 1, 0, 0),
            ('admin_locked_at', 'datetime2', 8, 6, 1),
            ('admin_locked_by', 'bigint', 8, 0, 1),
            ('admin_lock_reason', 'nvarchar', 1000, 0, 1),
            ('force_password_change', 'bit', 1, 0, 0),
            ('force_password_change_at', 'datetime2', 8, 6, 1),
            ('force_password_change_by', 'bigint', 8, 0, 1)
        ) AS e(column_name, type_name, max_length, scale_value, nullable_value)
        LEFT JOIN sys.columns c ON c.object_id = OBJECT_ID(N'users')
            AND c.name = e.column_name
        WHERE c.column_id IS NULL OR TYPE_NAME(c.user_type_id) <> e.type_name
            OR c.max_length <> e.max_length OR c.scale <> e.scale_value
            OR c.is_nullable <> e.nullable_value
    ) THROW 50011, 'Existing security column definition differs from expected schema.', 1;

    -- Dynamic SQL compiles after the new columns have been added.
    IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'users')
          AND name = N'CK_users_admin_lock_details')
        EXEC(N'ALTER TABLE users WITH CHECK ADD CONSTRAINT CK_users_admin_lock_details
            CHECK (admin_locked = 0 OR (admin_locked_at IS NOT NULL
                AND admin_locked_by IS NOT NULL AND admin_lock_reason IS NOT NULL
                AND LEN(LTRIM(RTRIM(admin_lock_reason))) > 0));');

    IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'users')
          AND name = N'CK_users_force_password_change_details')
        EXEC(N'ALTER TABLE users WITH CHECK ADD CONSTRAINT CK_users_force_password_change_details
            CHECK (force_password_change = 0 OR (force_password_change_at IS NOT NULL
                AND force_password_change_by IS NOT NULL));');

    COMMIT TRANSACTION;
    PRINT 'Step 5.3.4 completed successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO

-- Verification: no credentials or password hashes are selected.
SELECT c.name AS column_name, TYPE_NAME(c.user_type_id) AS data_type,
       c.max_length, c.scale, c.is_nullable, d.definition AS default_value
FROM sys.columns c
LEFT JOIN sys.default_constraints d ON d.object_id = c.default_object_id
WHERE c.object_id = OBJECT_ID(N'users')
  AND c.name IN ('admin_locked','admin_locked_at','admin_locked_by','admin_lock_reason',
                 'force_password_change','force_password_change_at','force_password_change_by')
ORDER BY c.column_id;

SELECT name, definition, is_disabled, is_not_trusted
FROM sys.check_constraints
WHERE parent_object_id = OBJECT_ID(N'users')
  AND name IN ('CK_users_admin_lock_details','CK_users_force_password_change_details');

SELECT COUNT_BIG(*) AS total_users,
       COUNT_BIG(CASE WHEN admin_locked = 1 THEN 1 END) AS administratively_locked_users,
       COUNT_BIG(CASE WHEN force_password_change = 1 THEN 1 END) AS forced_password_change_users
FROM users;
GO


USE [CinematographyDB];
GO
SET XACT_ABORT ON;
GO
BEGIN TRY
 BEGIN TRANSACTION;

 IF OBJECT_ID(N'users', N'U') IS NULL THROW 50020, 'Missing users', 1;

 IF OBJECT_ID(N'user_login_otp', N'U') IS NULL THROW 50020, 'Missing user_login_otp', 1;

 IF OBJECT_ID(N'user_login_devices', N'U') IS NULL THROW 50020, 'Missing user_login_devices', 1;

 IF OBJECT_ID(N'user_mfa', N'U') IS NULL THROW 50020, 'Missing user_mfa', 1;

 IF OBJECT_ID(N'user_mfa_challenges', N'U') IS NULL THROW 50020, 'Missing user_mfa_challenges', 1;

 IF OBJECT_ID(N'user_mfa_recovery_codes', N'U') IS NULL THROW 50020, 'Missing user_mfa_recovery_codes', 1;

 IF OBJECT_ID(N'user_password_history', N'U') IS NULL THROW 50020, 'Missing user_password_history', 1;

 IF OBJECT_ID(N'password_reset_tokens', N'U') IS NULL THROW 50020, 'Missing password_reset_tokens', 1;

 IF OBJECT_ID(N'user_email_change_requests', N'U') IS NULL THROW 50020, 'Missing user_email_change_requests', 1;

 IF OBJECT_ID(N'user_sessions', N'U') IS NULL THROW 50020, 'Missing user_sessions', 1;

 IF OBJECT_ID(N'refresh_tokens', N'U') IS NULL THROW 50020, 'Missing refresh_tokens', 1;

 IF OBJECT_ID(N'user_session_audit', N'U') IS NULL THROW 50020, 'Missing user_session_audit', 1;

-- 5.3.5 OTP snapshots; preserve legacy NULLs

 IF COL_LENGTH(N'user_login_otp', 'otp_length') IS NULL
  ALTER TABLE [user_login_otp] ADD [otp_length] int NULL;

 IF COL_LENGTH(N'user_login_otp', 'policy_version') IS NULL
  ALTER TABLE [user_login_otp] ADD [policy_version] bigint NULL;

 IF COL_LENGTH(N'user_login_otp', 'resend_available_at') IS NULL
  ALTER TABLE [user_login_otp] ADD [resend_available_at] datetime2(6) NULL;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_login_otp') AND name=N'CK_otp_snapshot_length')
  EXEC(N'ALTER TABLE [user_login_otp] WITH CHECK ADD CONSTRAINT [CK_otp_snapshot_length] CHECK (otp_length IS NULL OR otp_length BETWEEN 6 AND 8);');

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_login_otp') AND name=N'CK_otp_snapshot_version')
  EXEC(N'ALTER TABLE [user_login_otp] WITH CHECK ADD CONSTRAINT [CK_otp_snapshot_version] CHECK (policy_version IS NULL OR policy_version >= 0);');

-- 5.3.6 separate trusted credentials; known devices unchanged
 IF OBJECT_ID(N'user_trusted_devices',N'U') IS NULL
 BEGIN
 CREATE TABLE user_trusted_devices (
 trusted_device_id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,
 user_id bigint NOT NULL,
 device_name nvarchar(150) NOT NULL,
 device_hash char(64) NOT NULL,
 trust_token_hash char(64) COLLATE Latin1_General_100_BIN2 NOT NULL,
 trusted_at datetime2(6) NOT NULL DEFAULT SYSUTCDATETIME(),
 trust_expires_at datetime2(6) NOT NULL,
 last_used_at datetime2(6) NULL,
 ip_address varchar(45) NULL,
 user_agent nvarchar(1000) NULL,
 revoked_at datetime2(6) NULL,
 revoked_by bigint NULL,
 revocation_reason nvarchar(500) NULL,
 created_by varchar(50) NOT NULL,
 CONSTRAINT FK_trusted_devices_user FOREIGN KEY(user_id) REFERENCES users(user_id),
 CONSTRAINT UQ_trusted_devices_token UNIQUE(trust_token_hash),
 CONSTRAINT CK_trusted_devices_expiry CHECK(trust_expires_at > trusted_at),
 CONSTRAINT CK_trusted_devices_revocation CHECK(revoked_at IS NULL OR (revocation_reason IS NOT NULL AND LEN(LTRIM(RTRIM(revocation_reason))) > 0))
 );
 END;

-- 5.3.7 MFA

 IF COL_LENGTH(N'user_mfa', 'enabled_at') IS NULL
  ALTER TABLE [user_mfa] ADD [enabled_at] datetime2(6) NULL;

 IF COL_LENGTH(N'user_mfa', 'disabled_at') IS NULL
  ALTER TABLE [user_mfa] ADD [disabled_at] datetime2(6) NULL;

 IF COL_LENGTH(N'user_mfa', 'modified_at') IS NULL
  ALTER TABLE [user_mfa] ADD [modified_at] datetime2(6) NULL;

 IF COL_LENGTH(N'user_mfa', 'modified_by') IS NULL
  ALTER TABLE [user_mfa] ADD [modified_by] varchar(50) NULL;

 IF COL_LENGTH(N'user_mfa_challenges', 'max_attempts') IS NULL
  ALTER TABLE [user_mfa_challenges] ADD [max_attempts] int NOT NULL CONSTRAINT DF_mfa_challenge_max_attempts DEFAULT (5) WITH VALUES;

 IF COL_LENGTH(N'user_mfa_challenges', 'policy_version') IS NULL
  ALTER TABLE [user_mfa_challenges] ADD [policy_version] bigint NULL;

 IF COL_LENGTH(N'user_mfa_challenges', 'created_at') IS NULL
  ALTER TABLE [user_mfa_challenges] ADD [created_at] datetime2(6) NULL;

 IF COL_LENGTH(N'user_mfa_challenges', 'consumed_at') IS NULL
  ALTER TABLE [user_mfa_challenges] ADD [consumed_at] datetime2(6) NULL;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'CK_mfa_challenge_dynamic_attempts')
  EXEC(N'ALTER TABLE [user_mfa_challenges] WITH CHECK ADD CONSTRAINT [CK_mfa_challenge_dynamic_attempts] CHECK (max_attempts BETWEEN 3 AND 10 AND attempts BETWEEN 0 AND max_attempts);');

 IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'CK_mfa_challenge_attempts') ALTER TABLE user_mfa_challenges DROP CONSTRAINT CK_mfa_challenge_attempts;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'CK_mfa_challenge_policy_version')
  EXEC(N'ALTER TABLE [user_mfa_challenges] WITH CHECK ADD CONSTRAINT [CK_mfa_challenge_policy_version] CHECK (policy_version IS NULL OR policy_version >= 0);');

 IF COL_LENGTH(N'user_mfa_recovery_codes', 'created_at') IS NULL
  ALTER TABLE [user_mfa_recovery_codes] ADD [created_at] datetime2(6) NULL;

 IF COL_LENGTH(N'user_mfa_recovery_codes', 'revoked_at') IS NULL
  ALTER TABLE [user_mfa_recovery_codes] ADD [revoked_at] datetime2(6) NULL;

-- 5.3.8 recovery snapshots; keep existing history and email tables

 IF COL_LENGTH(N'password_reset_tokens', 'max_attempts') IS NULL
  ALTER TABLE [password_reset_tokens] ADD [max_attempts] int NOT NULL CONSTRAINT DF_password_reset_max_attempts DEFAULT (5) WITH VALUES;

 IF COL_LENGTH(N'password_reset_tokens', 'otp_length') IS NULL
  ALTER TABLE [password_reset_tokens] ADD [otp_length] int NULL;

 IF COL_LENGTH(N'password_reset_tokens', 'policy_version') IS NULL
  ALTER TABLE [password_reset_tokens] ADD [policy_version] bigint NULL;

 IF COL_LENGTH(N'password_reset_tokens', 'resend_available_at') IS NULL
  ALTER TABLE [password_reset_tokens] ADD [resend_available_at] datetime2(6) NULL;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'password_reset_tokens') AND name=N'CK_password_reset_dynamic_attempts')
  EXEC(N'ALTER TABLE [password_reset_tokens] WITH CHECK ADD CONSTRAINT [CK_password_reset_dynamic_attempts] CHECK (max_attempts BETWEEN 3 AND 10 AND attempts BETWEEN 0 AND max_attempts);');

 IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'password_reset_tokens') AND name=N'CK_password_reset_attempts') ALTER TABLE [password_reset_tokens] DROP CONSTRAINT CK_password_reset_attempts;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'password_reset_tokens') AND name=N'CK_password_reset_tokens_otp_length')
  EXEC(N'ALTER TABLE [password_reset_tokens] WITH CHECK ADD CONSTRAINT [CK_password_reset_tokens_otp_length] CHECK (otp_length IS NULL OR otp_length BETWEEN 6 AND 8);');

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'password_reset_tokens') AND name=N'CK_password_reset_tokens_policy_version')
  EXEC(N'ALTER TABLE [password_reset_tokens] WITH CHECK ADD CONSTRAINT [CK_password_reset_tokens_policy_version] CHECK (policy_version IS NULL OR policy_version >= 0);');

 IF COL_LENGTH(N'user_email_change_requests', 'otp_length') IS NULL
  ALTER TABLE [user_email_change_requests] ADD [otp_length] int NULL;

 IF COL_LENGTH(N'user_email_change_requests', 'policy_version') IS NULL
  ALTER TABLE [user_email_change_requests] ADD [policy_version] bigint NULL;

 IF COL_LENGTH(N'user_email_change_requests', 'resend_available_at') IS NULL
  ALTER TABLE [user_email_change_requests] ADD [resend_available_at] datetime2(6) NULL;

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_email_change_requests') AND name=N'CK_user_email_change_requests_otp_length')
  EXEC(N'ALTER TABLE [user_email_change_requests] WITH CHECK ADD CONSTRAINT [CK_user_email_change_requests_otp_length] CHECK (otp_length IS NULL OR otp_length BETWEEN 6 AND 8);');

 IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N'user_email_change_requests') AND name=N'CK_user_email_change_requests_policy_version')
  EXEC(N'ALTER TABLE [user_email_change_requests] WITH CHECK ADD CONSTRAINT [CK_user_email_change_requests_policy_version] CHECK (policy_version IS NULL OR policy_version >= 0);');

-- 5.3.9 existing session and refresh schema retained
-- 5.3.10 additional indexes; existing named indexes retained

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'user_trusted_devices') AND name=N'IX_trusted_devices_user')
  EXEC(N'CREATE NONCLUSTERED INDEX [IX_trusted_devices_user] ON [user_trusted_devices] (user_id, revoked_at, trust_expires_at) ;');

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'user_trusted_devices') AND name=N'IX_trusted_devices_expiry')
  EXEC(N'CREATE NONCLUSTERED INDEX [IX_trusted_devices_expiry] ON [user_trusted_devices] (trust_expires_at) ;');

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'IX_mfa_challenges_expiry')
  EXEC(N'CREATE NONCLUSTERED INDEX [IX_mfa_challenges_expiry] ON [user_mfa_challenges] (expires_at) ;');

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'user_mfa_challenges') AND name=N'IX_mfa_challenges_user')
  EXEC(N'CREATE NONCLUSTERED INDEX [IX_mfa_challenges_user] ON [user_mfa_challenges] (user_id, consumed, expires_at) ;');

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'user_mfa_recovery_codes') AND name=N'IX_mfa_recovery_available')
  EXEC(N'CREATE NONCLUSTERED INDEX [IX_mfa_recovery_available] ON [user_mfa_recovery_codes] (user_id, revoked_at, used_at) ;');

 IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'refresh_tokens') AND name=N'UX_refresh_tokens_active_session')
  EXEC(N'CREATE UNIQUE NONCLUSTERED INDEX [UX_refresh_tokens_active_session] ON [refresh_tokens] (session_id) WHERE token_status = ''ACTIVE'';');

 COMMIT TRANSACTION;
 PRINT 'Steps 5.3.5 through 5.3.10 migration completed.';
END TRY
BEGIN CATCH
 IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
 THROW;
END CATCH;
GO
-- Read-only verification; no secret/hash values returned

SELECT t.name AS table_name,c.name AS column_name,TYPE_NAME(c.user_type_id) AS data_type,c.is_nullable FROM sys.tables t JOIN sys.columns c ON c.object_id=t.object_id WHERE t.name IN (N'users',N'user_login_otp',N'user_login_devices',N'user_mfa',N'user_mfa_challenges',N'user_mfa_recovery_codes',N'user_password_history',N'password_reset_tokens',N'user_email_change_requests',N'user_sessions',N'refresh_tokens',N'user_session_audit',N'user_trusted_devices',N'authentication_settings',N'authentication_settings_history',N'authentication_ip_rules',N'otp_rate_limits') ORDER BY t.name,c.column_id;
SELECT t.name AS table_name,i.name AS index_name,i.is_unique,i.is_disabled,i.filter_definition FROM sys.tables t JOIN sys.indexes i ON i.object_id=t.object_id WHERE t.name IN (N'users',N'user_login_otp',N'user_login_devices',N'user_mfa',N'user_mfa_challenges',N'user_mfa_recovery_codes',N'user_password_history',N'password_reset_tokens',N'user_email_change_requests',N'user_sessions',N'refresh_tokens',N'user_session_audit',N'user_trusted_devices',N'authentication_settings',N'authentication_settings_history',N'authentication_ip_rules',N'otp_rate_limits') AND i.index_id>0 ORDER BY t.name,i.name;
SELECT OBJECT_NAME(parent_object_id) AS table_name,name,definition,is_disabled,is_not_trusted FROM sys.check_constraints WHERE  OBJECT_NAME(parent_object_id) IN (N'users',N'user_login_otp',N'user_login_devices',N'user_mfa',N'user_mfa_challenges',N'user_mfa_recovery_codes',N'user_password_history',N'password_reset_tokens', N'user_email_change_requests', N'user_sessions', N'refresh_tokens', N'user_session_audit', N'user_trusted_devices', N'authentication_settings', N'authentication_settings_history', N'authentication_ip_rules', N'otp_rate_limits');
SELECT session_id,COUNT(*) AS active_count FROM refresh_tokens WHERE token_status='ACTIVE' GROUP BY session_id HAVING COUNT(*)>1;
GO
