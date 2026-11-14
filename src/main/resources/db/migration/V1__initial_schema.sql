-- MySQL 8.0.16+ (enforced CHECK constraints). Fresh databases only.

CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    active BOOLEAN NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE customers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE customer_addresses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    address_name VARCHAR(100) NOT NULL,
    governorate VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    street VARCHAR(255) NOT NULL,
    floor_number VARCHAR(20),
    apartment_number VARCHAR(20),
    additional_details TEXT,
    default_address BOOLEAN NOT NULL
) ENGINE=InnoDB;

CREATE TABLE inventory_movements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_stock_id BIGINT NOT NULL,
    quantity_change DECIMAL(12,3) NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    order_id BIGINT,
    order_item_id BIGINT,
    merchant_id BIGINT NOT NULL,
    performed_by BIGINT NOT NULL,
    notes VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_inventory_movements_movement_type CHECK (movement_type IN ('OPENING', 'PURCHASE', 'SALE', 'RETURN', 'ADJUSTMENT'))
) ENGINE=InnoDB;

CREATE TABLE merchants (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    merchant_code VARCHAR(30) NOT NULL UNIQUE,
    business_name VARCHAR(150) NOT NULL,
    description TEXT,
    phone VARCHAR(20),
    governorate VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    street VARCHAR(255) NOT NULL,
    floor_number VARCHAR(20),
    apartment_number VARCHAR(20),
    additional_details TEXT,
    is_active BOOLEAN NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at DATETIME(6)
) ENGINE=InnoDB;

CREATE TABLE merchant_customers (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    first_order_at DATETIME(6) NOT NULL,
    last_order_at DATETIME(6) NOT NULL,
    blocked BOOLEAN NOT NULL,
    notes VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (merchant_id, customer_id)
) ENGINE=InnoDB;

CREATE TABLE merchant_settings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL UNIQUE,
    accepts_orders BOOLEAN NOT NULL,
    allows_shipping BOOLEAN NOT NULL,
    allows_pickup BOOLEAN NOT NULL,
    show_product_prices BOOLEAN NOT NULL,
    estimated_preparation_minutes INT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE merchant_stock (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    UNIQUE (merchant_id, product_id)
) ENGINE=InnoDB;

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    `read` BOOLEAN NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(30) NOT NULL UNIQUE,
    merchant_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    fulfillment_type VARCHAR(20) NOT NULL,
    shipping_address_id BIGINT,
    subtotal DECIMAL(12,2) NOT NULL,
    discount DECIMAL(12,2) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    customer_notes TEXT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_orders_fulfillment_type CHECK (fulfillment_type IN ('SHIPPING', 'PICKUP')),
    CONSTRAINT ck_orders_status CHECK (status IN ('NEW', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB;

CREATE TABLE order_items (
    merchant_id BIGINT NOT NULL,
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    unit_name VARCHAR(30) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    discount DECIMAL(12,2) NOT NULL,
    line_total DECIMAL(12,2) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE order_shipping_details (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE,
    recipient_name VARCHAR(150) NOT NULL,
    recipient_phone VARCHAR(20) NOT NULL,
    governorate VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    street VARCHAR(255) NOT NULL,
    floor_number VARCHAR(20),
    apartment_number VARCHAR(20),
    additional_details TEXT
) ENGINE=InnoDB;

CREATE TABLE order_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    old_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by BIGINT NOT NULL,
    notes VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT ck_order_status_history_old_status CHECK (old_status IN ('NEW', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_order_status_history_new_status CHECK (new_status IN ('NEW', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB;

CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    category_id BIGINT,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    price DECIMAL(12,2) NOT NULL,
    unit_name VARCHAR(30) NOT NULL,
    available BOOLEAN NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE shipments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE,
    tracking_number VARCHAR(100),
    delivery_status VARCHAR(30) NOT NULL,
    estimated_delivery_at DATETIME(6),
    shipped_at DATETIME(6),
    delivered_at DATETIME(6),
    notes TEXT,
    CONSTRAINT ck_shipments_delivery_status CHECK (delivery_status IN ('PENDING', 'SHIPPED', 'DELIVERED', 'FAILED', 'CANCELLED'))
) ENGINE=InnoDB;

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL,
    is_verified BOOLEAN NOT NULL,
    last_login_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at DATETIME(6)
) ENGINE=InnoDB;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
) ENGINE=InnoDB;

ALTER TABLE categories ADD CONSTRAINT fk_categories_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE customers ADD CONSTRAINT fk_customers_user_id FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE customer_addresses ADD CONSTRAINT fk_customer_addresses_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_inventory_movements_merchant_stock_id FOREIGN KEY (merchant_stock_id) REFERENCES merchant_stock (id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_inventory_movements_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_inventory_movements_order_item_id FOREIGN KEY (order_item_id) REFERENCES order_items (id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_inventory_movements_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_inventory_movements_performed_by FOREIGN KEY (performed_by) REFERENCES users (id);
ALTER TABLE merchants ADD CONSTRAINT fk_merchants_user_id FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE merchant_customers ADD CONSTRAINT fk_merchant_customers_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE merchant_customers ADD CONSTRAINT fk_merchant_customers_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE merchant_settings ADD CONSTRAINT fk_merchant_settings_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE merchant_stock ADD CONSTRAINT fk_merchant_stock_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE merchant_stock ADD CONSTRAINT fk_merchant_stock_product_id FOREIGN KEY (product_id) REFERENCES products (id);
ALTER TABLE notifications ADD CONSTRAINT fk_notifications_user_id FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE notifications ADD CONSTRAINT fk_notifications_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_shipping_address_id FOREIGN KEY (shipping_address_id) REFERENCES customer_addresses (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_product_id FOREIGN KEY (product_id) REFERENCES products (id);
ALTER TABLE order_shipping_details ADD CONSTRAINT fk_order_shipping_details_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE order_status_history ADD CONSTRAINT fk_order_status_history_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE order_status_history ADD CONSTRAINT fk_order_status_history_changed_by FOREIGN KEY (changed_by) REFERENCES users (id);
ALTER TABLE products ADD CONSTRAINT fk_products_merchant_id FOREIGN KEY (merchant_id) REFERENCES merchants (id);
ALTER TABLE products ADD CONSTRAINT fk_products_category_id FOREIGN KEY (category_id) REFERENCES categories (id);
ALTER TABLE shipments ADD CONSTRAINT fk_shipments_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE user_roles ADD CONSTRAINT fk_user_roles_user_id FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE user_roles ADD CONSTRAINT fk_user_roles_role_id FOREIGN KEY (role_id) REFERENCES roles (id);

-- Composite candidate keys preserve merchant/customer ownership.
ALTER TABLE categories ADD UNIQUE KEY uq_categories_owner (id, merchant_id);
ALTER TABLE products ADD UNIQUE KEY uq_products_owner (id, merchant_id);
ALTER TABLE orders ADD UNIQUE KEY uq_orders_owner (id, merchant_id);
ALTER TABLE customer_addresses ADD UNIQUE KEY uq_addresses_owner (id, customer_id);
ALTER TABLE merchant_stock ADD UNIQUE KEY uq_stock_owner (id, merchant_id);
ALTER TABLE order_items ADD UNIQUE KEY uq_items_source (id, order_id, merchant_id);
ALTER TABLE products ADD CONSTRAINT fk_product_category_owner FOREIGN KEY (category_id, merchant_id) REFERENCES categories (id, merchant_id);
ALTER TABLE merchant_stock ADD CONSTRAINT fk_stock_product_owner FOREIGN KEY (product_id, merchant_id) REFERENCES products (id, merchant_id);
ALTER TABLE order_items ADD CONSTRAINT fk_item_order_owner FOREIGN KEY (order_id, merchant_id) REFERENCES orders (id, merchant_id);
ALTER TABLE order_items ADD CONSTRAINT fk_item_product_owner FOREIGN KEY (product_id, merchant_id) REFERENCES products (id, merchant_id);
ALTER TABLE orders ADD CONSTRAINT fk_order_address_owner FOREIGN KEY (shipping_address_id, customer_id) REFERENCES customer_addresses (id, customer_id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_movement_stock_owner FOREIGN KEY (merchant_stock_id, merchant_id) REFERENCES merchant_stock (id, merchant_id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_movement_order_owner FOREIGN KEY (order_id, merchant_id) REFERENCES orders (id, merchant_id);
ALTER TABLE inventory_movements ADD CONSTRAINT fk_movement_item_source FOREIGN KEY (order_item_id, order_id, merchant_id) REFERENCES order_items (id, order_id, merchant_id);
ALTER TABLE inventory_movements ADD CONSTRAINT ck_movement_source CHECK (order_item_id IS NULL OR order_id IS NOT NULL);
ALTER TABLE inventory_movements ADD CONSTRAINT ck_movement_nonzero CHECK (quantity_change <> 0);
ALTER TABLE merchant_stock ADD CONSTRAINT ck_stock_quantity CHECK (quantity >= 0);
ALTER TABLE products ADD CONSTRAINT ck_product_price CHECK (price >= 0);
ALTER TABLE orders ADD CONSTRAINT ck_order_amounts CHECK (subtotal >= 0 AND discount >= 0 AND discount <= subtotal AND total_amount = subtotal - discount);
ALTER TABLE orders ADD CONSTRAINT ck_order_shipping CHECK ((fulfillment_type = 'SHIPPING' AND shipping_address_id IS NOT NULL) OR (fulfillment_type = 'PICKUP' AND shipping_address_id IS NULL));
ALTER TABLE order_items ADD CONSTRAINT ck_item_amounts CHECK (quantity > 0 AND unit_price >= 0 AND discount >= 0 AND discount <= ROUND(quantity * unit_price, 2) AND line_total = ROUND(quantity * unit_price, 2) - discount);
ALTER TABLE merchant_settings ADD CONSTRAINT ck_preparation_minutes CHECK (estimated_preparation_minutes IS NULL OR estimated_preparation_minutes >= 0);
CREATE INDEX ix_orders_merchant_status_created ON orders (merchant_id, status, created_at);
CREATE INDEX ix_orders_customer_created ON orders (customer_id, created_at);
CREATE INDEX ix_movements_stock_created ON inventory_movements (merchant_stock_id, created_at);
CREATE INDEX ix_notifications_user_read_created ON notifications (user_id, `read`, created_at);
CREATE INDEX ix_history_order_created ON order_status_history (order_id, created_at);
