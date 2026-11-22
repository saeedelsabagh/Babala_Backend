CREATE TABLE account_action_tokens (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 token_hash CHAR(64) NOT NULL,
 purpose VARCHAR(20) NOT NULL,
 email VARCHAR(150) NOT NULL,
 expires_at TIMESTAMP(6) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_account_action_token_hash UNIQUE(token_hash),
 CONSTRAINT fk_account_action_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT ck_account_action_purpose CHECK(purpose IN ('VERIFY_EMAIL','RESET_PASSWORD')),
 INDEX idx_account_action_user_purpose(user_id,purpose),
 INDEX idx_account_action_expiry(expires_at)
);
