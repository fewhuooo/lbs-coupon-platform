CREATE TABLE IF NOT EXISTS stores (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(64) NOT NULL DEFAULT '广州市',
    lat DOUBLE NOT NULL,
    lng DOUBLE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    version INT NOT NULL DEFAULT 0,
    created_at VARCHAR(32) NOT NULL,
    updated_at VARCHAR(32) NOT NULL,
    CONSTRAINT chk_stores_geo CHECK (lat >= -90 AND lat <= 90 AND lng >= -180 AND lng <= 180),
    INDEX idx_stores_status_geo (status, lat, lng)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    sku VARCHAR(64) NOT NULL UNIQUE,
    category VARCHAR(64) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    version INT NOT NULL DEFAULT 0,
    created_at VARCHAR(32) NOT NULL,
    updated_at VARCHAR(32) NOT NULL,
    CONSTRAINT chk_products_price CHECK (price > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coupons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(128) NOT NULL,
    description VARCHAR(512) NOT NULL DEFAULT '',
    coupon_type VARCHAR(32) NOT NULL,
    threshold_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount_value DECIMAL(10, 2) NOT NULL,
    total_stock INT NOT NULL,
    remaining_stock INT NOT NULL,
    per_user_limit INT NOT NULL DEFAULT 1,
    start_time VARCHAR(32) NOT NULL,
    end_time VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    store_scope VARCHAR(16) NOT NULL DEFAULT 'SELECTED',
    product_scope VARCHAR(16) NOT NULL DEFAULT 'SELECTED',
    version INT NOT NULL DEFAULT 0,
    created_at VARCHAR(32) NOT NULL,
    updated_at VARCHAR(32) NOT NULL,
    CONSTRAINT chk_coupons_stock CHECK (total_stock >= 1 AND remaining_stock >= 0 AND remaining_stock <= total_stock AND per_user_limit >= 1),
    CONSTRAINT chk_coupons_amount CHECK (threshold_amount >= 0 AND discount_value > 0),
    INDEX idx_coupons_status_time (status, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coupon_stores (
    coupon_id BIGINT NOT NULL,
    store_id BIGINT NOT NULL,
    PRIMARY KEY (coupon_id, store_id),
    INDEX idx_coupon_stores_store_id (store_id),
    CONSTRAINT fk_cs_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    CONSTRAINT fk_cs_store FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coupon_products (
    coupon_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (coupon_id, product_id),
    INDEX idx_coupon_products_product_id (product_id),
    CONSTRAINT fk_cp_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    CONSTRAINT fk_cp_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_coupons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    coupon_id BIGINT NOT NULL,
    claim_seq INT NOT NULL,
    idempotency_key VARCHAR(64) NULL,
    coupon_title VARCHAR(128) NOT NULL,
    coupon_type VARCHAR(32) NOT NULL,
    threshold_amount DECIMAL(10, 2) NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    start_time VARCHAR(32) NOT NULL,
    end_time VARCHAR(32) NOT NULL,
    matched_store_id BIGINT NOT NULL,
    matched_store_name VARCHAR(128) NOT NULL,
    matched_distance_m DOUBLE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'UNUSED',
    claimed_at VARCHAR(32) NOT NULL,
    used_at VARCHAR(32) NULL,
    UNIQUE INDEX uk_user_coupon_seq (user_id, coupon_id, claim_seq),
    UNIQUE INDEX uk_user_coupon_idem (user_id, idempotency_key),
    INDEX idx_user_coupons_coupon_id (coupon_id),
    CONSTRAINT fk_uc_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
