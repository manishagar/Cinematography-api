IF OBJECT_ID('phase7_template','U') IS NULL CREATE TABLE phase7_template(template_code varchar(50) PRIMARY KEY,subject nvarchar(200) NOT NULL,body nvarchar(4000) NOT NULL);
IF NOT EXISTS(SELECT 1 FROM phase7_template WHERE template_code='LOGIN_SUCCESS') INSERT phase7_template VALUES ('LOGIN_SUCCESS',N'Successful login',N'Your account was accessed successfully.');
