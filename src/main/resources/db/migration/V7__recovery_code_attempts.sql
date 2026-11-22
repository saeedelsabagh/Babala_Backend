ALTER TABLE account_action_tokens ADD COLUMN failed_attempts INT NOT NULL DEFAULT 0;
ALTER TABLE account_action_tokens ADD CONSTRAINT ck_recovery_attempts CHECK (failed_attempts BETWEEN 0 AND 5);
