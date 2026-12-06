CREATE SEQUENCE [dbo].[user_id_seq] 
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

INSERT INTO [dbo].[users]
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

ALTER TABLE dbo.users
ADD password_changed_dt DATETIME2(6) NULL,

    expiry_15_days_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_15_days DEFAULT (0),

    expiry_7_days_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_7_days DEFAULT (0),

    expiry_email_sent BIT NOT NULL
        CONSTRAINT DF_users_expiry_email DEFAULT (0);
GO


UPDATE dbo.users
SET expiry = DATEADD(DAY, 90, SYSUTCDATETIME()),
    expiry_15_days_email_sent = 0,
    expiry_7_days_email_sent = 0,
    expiry_email_sent = 0
WHERE status = 'ACTIVE';
GO

CREATE SEQUENCE [dbo].[banner_id_seq] 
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
IF COL_LENGTH('dbo.Banners','file_name') IS NULL ALTER TABLE dbo.Banners ADD file_name varchar(255) NULL;
IF COL_LENGTH('dbo.Banners','file_path') IS NULL ALTER TABLE dbo.Banners ADD file_path varchar(1000) NULL;
IF COL_LENGTH('dbo.Banners','file_size') IS NULL ALTER TABLE dbo.Banners ADD file_size bigint NULL;
IF COL_LENGTH('dbo.Banners','content_type') IS NULL ALTER TABLE dbo.Banners ADD content_type varchar(100) NULL;
GO
-- Back up first. Run migration separately if legacy image records exist.
IF OBJECT_ID('dbo.Banner_Images','U') IS NOT NULL
EXEC(N';WITH I AS (SELECT *, ROW_NUMBER() OVER(PARTITION BY banner_id ORDER BY image_id DESC) rn FROM dbo.Banner_Images WHERE status=1) UPDATE B SET file_name=I.file_name,file_path=I.file_path,file_size=I.file_size,content_type=I.content_type FROM dbo.Banners B JOIN I ON B.banner_id=I.banner_id WHERE B.banner_type=''IMAGE'' AND I.rn=1 AND B.file_path IS NULL');
GO

USE [CinematographyDB];
GO

IF COL_LENGTH('dbo.users', 'email_verified') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [email_verified] [bit] NOT NULL
        CONSTRAINT [DF_users_email_verified] DEFAULT (0);
END;
GO

IF COL_LENGTH('dbo.users', 'mobile_verified') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [mobile_verified] [bit] NOT NULL
        CONSTRAINT [DF_users_mobile_verified] DEFAULT (0);
END;
GO

IF COL_LENGTH('dbo.users', 'email_verified_at') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [email_verified_at] [datetime2](6) NULL;
END;
GO

IF COL_LENGTH('dbo.users', 'mobile_verified_at') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [mobile_verified_at] [datetime2](6) NULL;
END;
GO

IF COL_LENGTH('dbo.users', 'otp_login_enabled') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [otp_login_enabled] [bit] NOT NULL
        CONSTRAINT [DF_users_otp_login_enabled] DEFAULT (0);
END;
GO

IF COL_LENGTH('dbo.users', 'password_login_enabled') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [password_login_enabled] [bit] NOT NULL
        CONSTRAINT [DF_users_password_login_enabled] DEFAULT (1);
END;
GO

IF COL_LENGTH('dbo.users', 'last_login_method') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
    ADD [last_login_method] [varchar](20) NULL;
END;
GO

USE [CinematographyDB];
GO

IF OBJECT_ID(N'dbo.user_login_otp', N'U') IS NULL
BEGIN

    CREATE TABLE [dbo].[user_login_otp] (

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
            REFERENCES [dbo].[users] ([user_id]),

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
    AND object_id = OBJECT_ID('dbo.user_login_otp')
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_user_login_otp_user]
    ON [dbo].[user_login_otp] (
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
    AND object_id = OBJECT_ID('dbo.user_login_otp')
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_user_login_otp_expiry]
    ON [dbo].[user_login_otp] (
        [otp_status],
        [expires_at]
    );
END;
GO

USE [CinematographyDB];
GO

ALTER TABLE [dbo].[users]
ALTER COLUMN [username] [varchar](50) NOT NULL;
GO

ALTER TABLE [dbo].[users]
ALTER COLUMN [hash] [varchar](128) NOT NULL;
GO


USE [CinematographyDB];
GO

CREATE TABLE [dbo].[otp_rate_limits](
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

ALTER TABLE [dbo].[otp_rate_limits]
ADD CONSTRAINT [DF_otp_rate_limits_count]
DEFAULT (0) FOR [request_count];
GO

ALTER TABLE [dbo].[otp_rate_limits]
ADD CONSTRAINT [DF_otp_rate_limits_created_at]
DEFAULT (SYSUTCDATETIME()) FOR [created_at];
GO

CREATE NONCLUSTERED INDEX [IX_otp_rate_limits_expires_at]
ON [dbo].[otp_rate_limits] ([expires_at]);
GO