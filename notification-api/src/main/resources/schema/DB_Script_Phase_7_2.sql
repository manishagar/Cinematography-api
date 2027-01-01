IF OBJECT_ID('phase7_rule','U') IS NULL CREATE TABLE phase7_rule(rule_code varchar(50) PRIMARY KEY,channel varchar(10) NOT NULL,enabled bit NOT NULL DEFAULT 0);
IF NOT EXISTS(SELECT 1 FROM phase7_rule WHERE rule_code='LOGIN_SUCCESS') INSERT phase7_rule(rule_code,channel,enabled) VALUES ('LOGIN_SUCCESS','EMAIL',0);
