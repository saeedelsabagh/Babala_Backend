ALTER TABLE delivery_requests ADD forwarded_by_merchant_id BIGINT NULL;
ALTER TABLE delivery_requests ADD CONSTRAINT fk_delivery_forwarded_by FOREIGN KEY (forwarded_by_merchant_id) REFERENCES merchants(id);
CREATE TABLE delivery_request_transfers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 delivery_request_id BIGINT NOT NULL,
 from_merchant_id BIGINT NOT NULL,
 to_merchant_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_transfer_request FOREIGN KEY (delivery_request_id) REFERENCES delivery_requests(id),
 CONSTRAINT fk_transfer_from FOREIGN KEY (from_merchant_id) REFERENCES merchants(id),
 CONSTRAINT fk_transfer_to FOREIGN KEY (to_merchant_id) REFERENCES merchants(id),
 INDEX ix_transfer_request (delivery_request_id,id)
) ENGINE=InnoDB;
