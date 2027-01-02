IF COL_LENGTH('phase7_delivery','recipient_masked') IS NULL ALTER TABLE phase7_delivery ADD recipient_masked nvarchar(320) NULL;
IF COL_LENGTH('phase7_delivery','subject_label') IS NULL ALTER TABLE phase7_delivery ADD subject_label nvarchar(200) NULL;
