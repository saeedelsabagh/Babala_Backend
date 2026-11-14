ALTER TABLE users ADD phone VARCHAR(20) UNIQUE, ADD backup_phone VARCHAR(20);
ALTER TABLE merchants ADD bank_account VARCHAR(100), MODIFY street VARCHAR(500) NOT NULL;
ALTER TABLE merchant_settings ADD show_product_quantities BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE products ADD sku VARCHAR(60), ADD UNIQUE KEY uq_products_merchant_sku (merchant_id,sku);
ALTER TABLE orders ADD version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE customer_addresses MODIFY street VARCHAR(500) NOT NULL;
ALTER TABLE order_shipping_details MODIFY street VARCHAR(500) NOT NULL;
CREATE TABLE complaints (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 merchant_id BIGINT NOT NULL, customer_id BIGINT NOT NULL,
 subject VARCHAR(150) NOT NULL, message VARCHAR(2000) NOT NULL,
 status VARCHAR(20) NOT NULL, version BIGINT NOT NULL DEFAULT 0,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_complaint_merchant FOREIGN KEY (merchant_id) REFERENCES merchants(id),
 CONSTRAINT fk_complaint_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
 CONSTRAINT fk_complaint_relationship FOREIGN KEY (merchant_id,customer_id) REFERENCES merchant_customers(merchant_id,customer_id),
 CONSTRAINT ck_complaint_status CHECK (status IN ('OPEN','RESOLVED'))
) ENGINE=InnoDB;
CREATE TABLE auth_sessions (
 id VARCHAR(36) NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, expires_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_auth_session_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;
INSERT INTO roles(name) SELECT 'CUSTOMER' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name='CUSTOMER');
INSERT INTO roles(name) SELECT 'MERCHANT' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name='MERCHANT');
CREATE INDEX ix_merchants_name_active ON merchants(business_name,is_active);
CREATE INDEX ix_products_merchant_name ON products(merchant_id,name);
CREATE INDEX ix_products_merchant_available ON products(merchant_id,available,id);
CREATE INDEX ix_customers_name ON customers(full_name);
CREATE INDEX ix_orders_merchant_created ON orders(merchant_id,created_at);
CREATE INDEX ix_orders_merchant_customer_id ON orders(merchant_id,customer_id,id);
CREATE INDEX ix_orders_customer_id ON orders(customer_id,id);
CREATE INDEX ix_complaints_merchant_status_id ON complaints(merchant_id,status,id);
CREATE INDEX ix_complaints_customer_id ON complaints(customer_id,id);
CREATE INDEX ix_complaints_merchant_customer ON complaints(merchant_id,customer_id,id);
CREATE INDEX ix_addresses_customer_default ON customer_addresses(customer_id,default_address);
CREATE INDEX ix_auth_sessions_expires ON auth_sessions(expires_at);
