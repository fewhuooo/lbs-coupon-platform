CREATE TABLE IF NOT EXISTS stores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    address TEXT NOT NULL,
    city TEXT NOT NULL DEFAULT '广州市',
    lat REAL NOT NULL,
    lng REAL NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_stores_status_geo ON stores(status, lat, lng);

CREATE TABLE IF NOT EXISTS products (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    sku TEXT NOT NULL UNIQUE,
    category TEXT NOT NULL,
    price REAL NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS coupons (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    description TEXT DEFAULT '',
    coupon_type TEXT NOT NULL,
    threshold_amount REAL NOT NULL DEFAULT 0,
    discount_value REAL NOT NULL,
    total_stock INTEGER NOT NULL,
    remaining_stock INTEGER NOT NULL,
    per_user_limit INTEGER NOT NULL DEFAULT 1,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    store_scope TEXT NOT NULL DEFAULT 'SELECTED',
    product_scope TEXT NOT NULL DEFAULT 'SELECTED',
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_coupons_status_time ON coupons(status, start_time, end_time);

CREATE TABLE IF NOT EXISTS coupon_stores (
    coupon_id INTEGER NOT NULL,
    store_id INTEGER NOT NULL,
    PRIMARY KEY (coupon_id, store_id),
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    FOREIGN KEY (store_id) REFERENCES stores(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_coupon_stores_store_id ON coupon_stores(store_id);

CREATE TABLE IF NOT EXISTS coupon_products (
    coupon_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    PRIMARY KEY (coupon_id, product_id),
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_coupons (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id TEXT NOT NULL,
    coupon_id INTEGER NOT NULL,
    matched_store_id INTEGER NOT NULL,
    matched_store_name TEXT NOT NULL,
    matched_distance_m REAL NOT NULL,
    status TEXT NOT NULL DEFAULT 'UNUSED',
    claimed_at TEXT NOT NULL,
    used_at TEXT,
    FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_coupons_user_coupon ON user_coupons(user_id, coupon_id);
