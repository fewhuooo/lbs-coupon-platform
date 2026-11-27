CREATE TABLE IF NOT EXISTS stores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    address TEXT NOT NULL,
    city TEXT NOT NULL DEFAULT '广州市',
    lat REAL NOT NULL CHECK (lat >= -90 AND lat <= 90),
    lng REAL NOT NULL CHECK (lng >= -180 AND lng <= 180),
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    version INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stores_status_geo ON stores(status, lat, lng);

CREATE TABLE IF NOT EXISTS products (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    sku TEXT NOT NULL UNIQUE,
    category TEXT NOT NULL,
    price NUMERIC NOT NULL CHECK (price > 0),
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    version INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS coupons (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    description TEXT DEFAULT '',
    coupon_type TEXT NOT NULL,
    threshold_amount NUMERIC NOT NULL DEFAULT 0 CHECK (threshold_amount >= 0),
    discount_value NUMERIC NOT NULL CHECK (discount_value > 0),
    total_stock INTEGER NOT NULL CHECK (total_stock >= 1),
    remaining_stock INTEGER NOT NULL CHECK (remaining_stock >= 0 AND remaining_stock <= total_stock),
    per_user_limit INTEGER NOT NULL DEFAULT 1 CHECK (per_user_limit >= 1),
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    store_scope TEXT NOT NULL DEFAULT 'SELECTED',
    product_scope TEXT NOT NULL DEFAULT 'SELECTED',
    version INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_coupons_status_time ON coupons(status, start_time, end_time);

CREATE TABLE IF NOT EXISTS coupon_stores (
    coupon_id INTEGER NOT NULL,
    store_id INTEGER NOT NULL,
    PRIMARY KEY (coupon_id, store_id),
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_coupon_stores_store_id ON coupon_stores(store_id);

CREATE TABLE IF NOT EXISTS coupon_products (
    coupon_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    PRIMARY KEY (coupon_id, product_id),
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_coupon_products_product_id ON coupon_products(product_id);

CREATE TABLE IF NOT EXISTS user_coupons (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id TEXT NOT NULL,
    coupon_id INTEGER NOT NULL,
    claim_seq INTEGER NOT NULL,
    idempotency_key TEXT,
    coupon_title TEXT NOT NULL,
    coupon_type TEXT NOT NULL,
    threshold_amount NUMERIC NOT NULL,
    discount_value NUMERIC NOT NULL,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    matched_store_id INTEGER NOT NULL,
    matched_store_name TEXT NOT NULL,
    matched_distance_m REAL NOT NULL,
    status TEXT NOT NULL DEFAULT 'UNUSED',
    claimed_at TEXT NOT NULL,
    used_at TEXT,
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE RESTRICT
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_user_coupon_seq ON user_coupons(user_id, coupon_id, claim_seq);
CREATE UNIQUE INDEX IF NOT EXISTS uk_user_coupon_idem ON user_coupons(user_id, idempotency_key);
CREATE INDEX IF NOT EXISTS idx_user_coupons_coupon_id ON user_coupons(coupon_id);
