-- Password recovery moves from a 4-digit code to an e-mailed link with a 128-bit code.
-- Only the SHA-256 of the code is stored (code_hash) and wrong attempts are counted per link.
-- Run once on any database created before this change (ddl-auto=update neither drops the old
-- NOT NULL "code" column nor widens it). Idempotent; pending 4-digit codes are discarded.

BEGIN;

DELETE FROM tb_recovery_password;

ALTER TABLE tb_recovery_password DROP COLUMN IF EXISTS code;
ALTER TABLE tb_recovery_password ADD COLUMN IF NOT EXISTS code_hash varchar(64) NOT NULL;
ALTER TABLE tb_recovery_password ADD COLUMN IF NOT EXISTS failed_attempts integer NOT NULL DEFAULT 0;

COMMIT;
