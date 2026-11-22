ALTER TABLE products ADD low_stock_threshold DECIMAL(12,3) NULL;
ALTER TABLE products ADD CONSTRAINT ck_products_low_stock_threshold CHECK (low_stock_threshold IS NULL OR low_stock_threshold >= 0);
ALTER TABLE merchants
 ADD bank_name VARCHAR(150),
 ADD account_holder VARCHAR(150),
 ADD iban VARCHAR(34),
 ADD instapay_address VARCHAR(150),
 ADD vodafone_cash VARCHAR(20),
 ADD wallet_name VARCHAR(100),
 ADD wallet_number VARCHAR(20),
 ADD offers_delivery BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE complaints DROP CHECK ck_complaint_status;
ALTER TABLE complaints ADD CONSTRAINT ck_complaint_status CHECK (status IN ('OPEN','IN_PROGRESS','RESOLVED'));
CREATE TABLE delivery_requests (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 order_id BIGINT NOT NULL,
 delivery_merchant_id BIGINT NOT NULL,
 destination VARCHAR(500) NOT NULL,
 notes VARCHAR(1000),
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 active_order_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING','ACCEPTED') THEN order_id ELSE NULL END) STORED,
 version BIGINT NOT NULL DEFAULT 0,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 UNIQUE KEY uq_delivery_request_active_order(active_order_id),
 CONSTRAINT fk_delivery_request_order FOREIGN KEY (order_id) REFERENCES orders(id),
 CONSTRAINT fk_delivery_request_merchant FOREIGN KEY (delivery_merchant_id) REFERENCES merchants(id),
 CONSTRAINT ck_delivery_request_status CHECK (status IN ('PENDING','ACCEPTED','REJECTED','COMPLETED','CANCELLED'))
) ENGINE=InnoDB;
CREATE INDEX ix_delivery_requests_merchant_status ON delivery_requests(delivery_merchant_id,status,id);
CREATE INDEX ix_delivery_requests_order_status ON delivery_requests(order_id,status,id);
CREATE INDEX ix_merchants_delivery ON merchants(offers_delivery,is_active,business_name,id);
