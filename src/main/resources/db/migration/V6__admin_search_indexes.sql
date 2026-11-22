CREATE INDEX ix_customers_full_name_id ON customers(full_name,id);
CREATE INDEX ix_merchants_business_name_id ON merchants(business_name,id);
CREATE INDEX ix_orders_status_created_id ON orders(status,created_at,id);
