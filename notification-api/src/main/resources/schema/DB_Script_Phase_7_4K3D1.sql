IF COL_LENGTH('phase7_rule','priority') IS NULL ALTER TABLE phase7_rule ADD priority int NOT NULL CONSTRAINT DF_phase7_rule_priority DEFAULT 100;
IF COL_LENGTH('phase7_rule','recipient_domain') IS NULL ALTER TABLE phase7_rule ADD recipient_domain varchar(253) NOT NULL CONSTRAINT DF_phase7_rule_domain DEFAULT '';
