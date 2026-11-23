ALTER TABLE orders DROP CHECK ck_orders_fulfillment_type;
ALTER TABLE orders DROP CHECK ck_order_shipping;
ALTER TABLE orders ADD table_number VARCHAR(40) NULL;
ALTER TABLE orders ADD CONSTRAINT ck_orders_fulfillment_type CHECK (fulfillment_type IN ('SHIPPING','PICKUP','DINE_IN'));
ALTER TABLE orders ADD CONSTRAINT ck_order_shipping CHECK ((fulfillment_type='SHIPPING' AND shipping_address_id IS NOT NULL) OR (fulfillment_type IN ('PICKUP','DINE_IN') AND shipping_address_id IS NULL));
ALTER TABLE orders ADD CONSTRAINT ck_order_table_number CHECK (fulfillment_type='DINE_IN' OR table_number IS NULL);
