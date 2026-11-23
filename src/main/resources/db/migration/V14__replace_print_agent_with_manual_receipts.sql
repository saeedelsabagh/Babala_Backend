CREATE TABLE receipt_prints (
 id VARCHAR(100) NOT NULL PRIMARY KEY,
 merchant_id BIGINT NOT NULL,
 kind VARCHAR(16) NOT NULL,
 source_id BIGINT NOT NULL,
 confirmed_at DATETIME(6) NOT NULL,
 CONSTRAINT fk_receipt_merchant FOREIGN KEY (merchant_id) REFERENCES merchants(id),
 CONSTRAINT uk_receipt_source UNIQUE(merchant_id,kind,source_id)
) ENGINE=InnoDB;
INSERT INTO receipt_prints(id,merchant_id,kind,source_id,confirmed_at)
 SELECT CONCAT(merchant_id,':',source_type,':',source_id),merchant_id,source_type,source_id,UTC_TIMESTAMP(6)
 FROM print_jobs WHERE status='SPOOLED';
DROP TABLE print_jobs;
DROP TABLE print_devices;
ALTER TABLE merchant_settings DROP COLUMN auto_print_orders;
