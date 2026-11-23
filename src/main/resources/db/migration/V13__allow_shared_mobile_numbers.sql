ALTER TABLE users DROP INDEX phone;
CREATE INDEX ix_users_phone ON users(phone);
