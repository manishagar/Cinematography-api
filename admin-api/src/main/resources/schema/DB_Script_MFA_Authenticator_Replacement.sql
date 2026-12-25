IF COL_LENGTH('user_mfa_enrollment','replacement') IS NULL
 ALTER TABLE user_mfa_enrollment ADD replacement bit NOT NULL CONSTRAINT DF_mfa_enrollment_replacement DEFAULT (0);
