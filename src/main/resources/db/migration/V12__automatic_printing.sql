ALTER TABLE merchant_settings ADD auto_print_orders BIT NOT NULL DEFAULT b'0';
CREATE TABLE print_devices (
 id VARCHAR(36) NOT NULL PRIMARY KEY, merchant_id BIGINT NOT NULL UNIQUE,
 name VARCHAR(120) NOT NULL, access_hash VARCHAR(64) NOT NULL UNIQUE,
 refresh_hash VARCHAR(64) NOT NULL UNIQUE, previous_refresh_hash VARCHAR(64), refresh_request_id VARCHAR(36),
 credential_stamp VARCHAR(64) NOT NULL, access_expires_at DATETIME(6) NOT NULL, refresh_expires_at DATETIME(6) NOT NULL,
 epoch BIGINT NOT NULL DEFAULT 0, version BIGINT NOT NULL DEFAULT 0, revoked BIT NOT NULL DEFAULT b'0',
 CONSTRAINT fk_print_device_merchant FOREIGN KEY (merchant_id) REFERENCES merchants(id),
 INDEX ix_print_refresh_previous(previous_refresh_hash)
) ENGINE=InnoDB;
CREATE TABLE print_jobs (
 id VARCHAR(36) NOT NULL PRIMARY KEY, merchant_id BIGINT NOT NULL, order_id BIGINT NOT NULL,
 source_type VARCHAR(16) NOT NULL, source_id BIGINT NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
 device_id VARCHAR(36), device_epoch BIGINT, lease VARCHAR(36), lease_expires_at DATETIME(6),
 created_at DATETIME(6) NOT NULL, next_attempt_at DATETIME(6) NOT NULL, attempts INT NOT NULL DEFAULT 0,
 last_error VARCHAR(60), version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT fk_print_job_merchant FOREIGN KEY (merchant_id) REFERENCES merchants(id),
 CONSTRAINT fk_print_job_order FOREIGN KEY (order_id) REFERENCES orders(id),
 CONSTRAINT fk_print_job_device FOREIGN KEY (device_id) REFERENCES print_devices(id),
 CONSTRAINT uk_print_source UNIQUE(merchant_id,source_type,source_id),
 CONSTRAINT ck_print_job_type CHECK(source_type IN ('ORDER','DELIVERY')),
 CONSTRAINT ck_print_job_status CHECK(status IN ('PENDING','CLAIMED','PRINTING','SPOOLED','FAILED','UNCERTAIN','CANCELLED')),
 CONSTRAINT ck_print_job_attempts CHECK(attempts>=0),
 INDEX ix_print_pending(merchant_id,status,next_attempt_at,created_at), INDEX ix_print_order(order_id,status)
) ENGINE=InnoDB;
