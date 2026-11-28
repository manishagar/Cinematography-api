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


IF OBJECT_ID(N'Banner_Images', N'U') IS NULL
BEGIN
    CREATE TABLE Banner_Images
    (
        image_id BIGINT IDENTITY(1,1)
            CONSTRAINT PK_Banner_Images PRIMARY KEY,

        banner_id BIGINT NOT NULL,

        file_name NVARCHAR(255) NOT NULL,

        file_path NVARCHAR(1000) NOT NULL,

        file_size BIGINT NOT NULL,

        content_type VARCHAR(100) NOT NULL,

        image_type VARCHAR(10) NOT NULL,

        status BIT NOT NULL
            CONSTRAINT DF_Banner_Images_Status
            DEFAULT (1),

        -- Audit columns

        created_by BIGINT NOT NULL,

        created_on DATETIME2(3) NOT NULL
            CONSTRAINT DF_Banner_Images_CreatedOn
            DEFAULT SYSUTCDATETIME(),

        modified_by BIGINT NULL,

        modified_on DATETIME2(3) NULL,

        -- Foreign key

        CONSTRAINT FK_Banner_Images_Banners
            FOREIGN KEY (banner_id)
            REFERENCES dbo.Banners(banner_id),

        -- Maximum image size: 10 MB

        CONSTRAINT CK_Banner_Images_Size
            CHECK (
                file_size BETWEEN 1 AND 10485760
            ),

        -- Image content type validation

        CONSTRAINT CK_Banner_Images_ContentType
            CHECK (
                content_type IN (
                    'image/png',
                    'image/jpeg'
                )
            ),

        -- Image type validation

        CONSTRAINT CK_Banner_Images_Type
            CHECK (
                (
                    image_type = 'PNG'
                    AND content_type = 'image/png'
                )
                OR
                (
                    image_type IN ('JPG', 'JPEG')
                    AND content_type = 'image/jpeg'
                )
            ),

        -- Audit validation

        CONSTRAINT CK_Banner_Images_Modified
            CHECK (
                (
                    modified_by IS NULL
                    AND modified_on IS NULL
                )
                OR
                (
                    modified_by IS NOT NULL
                    AND modified_on IS NOT NULL
                    AND modified_on >= created_on
                )
            )
    );

    CREATE UNIQUE INDEX UX_Banner_Images_Active
        ON Banner_Images(banner_id)
        WHERE status = 1;

    CREATE INDEX IX_Banner_Images_BannerId
        ON .Banner_Images(banner_id);
END;
GO


IF OBJECT_ID(N'Folders', N'U') IS NULL
BEGIN

    CREATE TABLE Folders (

        folder_id BIGINT IDENTITY(1,1) PRIMARY KEY,

        parent_folder_id BIGINT NULL,

        folder_name NVARCHAR(255) NOT NULL,

        description NVARCHAR(1000) NULL,

        language_code VARCHAR(10) NOT NULL DEFAULT 'en',

        status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

        created_by NVARCHAR(255) NOT NULL,

        created_dt DATETIME2 NOT NULL
            DEFAULT SYSUTCDATETIME(),

        modified_by NVARCHAR(255) NULL,

        updated_dt DATETIME2 NULL,

        CONSTRAINT FK_Folders_Parent
            FOREIGN KEY (parent_folder_id)
            REFERENCES Folders(folder_id),

        CONSTRAINT CK_Folders_Status
            CHECK (status IN ('ACTIVE', 'DELETED'))
    );

    CREATE UNIQUE INDEX UX_Folders_Active_Name
    ON Folders(parent_folder_id, folder_name)
    WHERE status = 'ACTIVE';

END;
GO

IF OBJECT_ID(N'Files', N'U') IS NULL
BEGIN

    CREATE TABLE Files (

        file_id BIGINT IDENTITY(1,1) PRIMARY KEY,

        folder_id BIGINT NULL,

        file_name NVARCHAR(255) NOT NULL,

        file_path NVARCHAR(2000) NOT NULL,

        file_size BIGINT NOT NULL,

        content_type VARCHAR(255) NULL,

        status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

        created_by NVARCHAR(255) NOT NULL,

        created_dt DATETIME2 NOT NULL
            DEFAULT SYSUTCDATETIME(),

        modified_by NVARCHAR(255) NULL,

        updated_dt DATETIME2 NULL,

        CONSTRAINT FK_Files_Folders
            FOREIGN KEY (folder_id)
            REFERENCES Folders(folder_id),

        CONSTRAINT CK_Files_Status
            CHECK (status IN ('ACTIVE', 'DELETED')),

        CONSTRAINT CK_Files_Size
            CHECK (file_size >= 0)
    );

    CREATE INDEX IX_Files_Folder
    ON Files(folder_id, status);

END;
GO