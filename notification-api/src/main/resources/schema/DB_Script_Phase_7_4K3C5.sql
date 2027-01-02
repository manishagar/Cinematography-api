IF COL_LENGTH('phase7_template','archived') IS NULL ALTER TABLE phase7_template ADD archived bit NOT NULL CONSTRAINT DF_phase7_template_archived DEFAULT 0;
