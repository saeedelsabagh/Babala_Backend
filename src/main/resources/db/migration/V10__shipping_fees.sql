ALTER TABLE merchant_settings ADD shipping_fee DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE merchant_settings ADD CONSTRAINT ck_settings_shipping_fee CHECK (shipping_fee >= 0);
ALTER TABLE orders ADD shipping_fee DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD CONSTRAINT ck_order_shipping_fee CHECK (shipping_fee >= 0 AND (fulfillment_type='SHIPPING' OR shipping_fee=0));
ALTER TABLE orders DROP CHECK ck_order_amounts;
ALTER TABLE orders ADD CONSTRAINT ck_order_amounts CHECK (subtotal >= 0 AND discount >= 0 AND discount <= subtotal AND total_amount = subtotal - discount + shipping_fee);
