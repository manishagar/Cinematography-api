SET XACT_ABORT ON;
BEGIN TRAN;
IF OBJECT_ID('phase7_rule_condition_set','U') IS NULL
 CREATE TABLE phase7_rule_condition_set (rule_code varchar(50) PRIMARY KEY, version_no bigint NOT NULL);
IF OBJECT_ID('phase7_rule_condition','U') IS NULL
 CREATE TABLE phase7_rule_condition (rule_code varchar(50) NOT NULL, priority int NOT NULL CHECK(priority BETWEEN 1 AND 1000), recipient_domain varchar(253) NOT NULL, decision varchar(4) NOT NULL CHECK(decision IN ('SEND','SKIP')), PRIMARY KEY(rule_code,priority), FOREIGN KEY(rule_code) REFERENCES phase7_rule_condition_set(rule_code));
IF NOT EXISTS(SELECT 1 FROM phase7_rule_condition_set WHERE rule_code='LOGIN_SUCCESS') INSERT INTO phase7_rule_condition_set VALUES('LOGIN_SUCCESS',0);
COMMIT;
