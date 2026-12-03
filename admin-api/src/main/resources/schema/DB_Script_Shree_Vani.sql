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
