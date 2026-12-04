-- V8: Align legacy V1-V7 schema with full Siya Vastra e-commerce domain schema (MySQL 8+ idempotent)

DELIMITER $$
DROP PROCEDURE IF EXISTS siya_vastra_align_schema $$
CREATE PROCEDURE siya_vastra_align_schema()
BEGIN
    -- 1. Align users table columns added after V1
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'username'
    ) THEN
        ALTER TABLE users ADD COLUMN username VARCHAR(100) NULL;
        UPDATE users SET username = SUBSTRING_INDEX(email, '@', 1) WHERE username IS NULL;
        ALTER TABLE users MODIFY COLUMN username VARCHAR(100) NOT NULL;
        ALTER TABLE users ADD CONSTRAINT uq_users_username UNIQUE (username);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'password'
    ) THEN
        IF EXISTS (
            SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'password_hash'
        ) THEN
            ALTER TABLE users CHANGE COLUMN password_hash password VARCHAR(255) NOT NULL;
        ELSE
            ALTER TABLE users ADD COLUMN password VARCHAR(255) NOT NULL;
        END IF;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role'
    ) THEN
        ALTER TABLE users ADD COLUMN role ENUM('ADMIN', 'CUSTOMER') NOT NULL DEFAULT 'CUSTOMER';
    END IF;

    -- 2. Align products soft-delete flag added after V5
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'is_deleted'
    ) THEN
        ALTER TABLE products ADD COLUMN is_deleted BIT(1) NOT NULL DEFAULT b'0';
    END IF;
END $$
DELIMITER ;

CALL siya_vastra_align_schema();
DROP PROCEDURE IF EXISTS siya_vastra_align_schema;

-- 3. Tokens table
CREATE TABLE IF NOT EXISTS tokens (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    token       VARCHAR(1000) NOT NULL,
    user_id     BIGINT        NOT NULL,
    expiry_time DATETIME(6)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Cart items
CREATE TABLE IF NOT EXISTS cart_items (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    user_id            BIGINT       NOT NULL,
    product_id         BIGINT       NOT NULL,
    quantity           INT          NOT NULL,
    customization_note VARCHAR(500) NULL,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cart_user    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Coupons
CREATE TABLE IF NOT EXISTS coupons (
    id                  BIGINT                     NOT NULL AUTO_INCREMENT,
    code                VARCHAR(40)                NOT NULL,
    description         VARCHAR(255)               NOT NULL,
    discount_type       ENUM('FLAT', 'PERCENTAGE') NOT NULL,
    discount_value      DECIMAL(10,2)              NOT NULL,
    min_order_amount    DECIMAL(10,2)              NOT NULL,
    max_discount_amount DECIMAL(10,2)              NULL,
    expires_at          DATETIME(6)                NULL,
    active              BIT(1)                     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_coupons_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Orders
CREATE TABLE IF NOT EXISTS orders (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    user_id            BIGINT        NOT NULL,
    order_number       VARCHAR(40)   NOT NULL,
    subtotal           DECIMAL(12,2) NOT NULL,
    shipping_fee       DECIMAL(10,2) NOT NULL,
    coupon_code        VARCHAR(40)   NULL,
    discount_amount    DECIMAL(12,2) NULL,
    total_amount       DECIMAL(12,2) NOT NULL,
    currency           VARCHAR(10)   NOT NULL,
    status             ENUM('CANCELLED','CONFIRMED','EXPIRED','PAID','PAYMENT_FAILED','PAYMENT_PENDING','REFUNDED','REFUND_REQUIRED','SUCCESS') NOT NULL,
    fulfillment_status ENUM('CANCELLED','CONFIRMED','DELIVERED','PACKED','SHIPPED') NULL,
    shipping_name      VARCHAR(120)  NOT NULL,
    shipping_phone     VARCHAR(20)   NOT NULL,
    address_line1      VARCHAR(255)  NOT NULL,
    address_line2      VARCHAR(255)  NULL,
    city               VARCHAR(100)  NOT NULL,
    state              VARCHAR(100)  NOT NULL,
    postal_code        VARCHAR(20)   NOT NULL,
    country            VARCHAR(100)  NOT NULL,
    retry_count        INT           NOT NULL,
    max_retries        INT           NOT NULL,
    expires_at         DATETIME(6)   NOT NULL,
    packed_at          DATETIME(6)   NULL,
    shipped_at         DATETIME(6)   NULL,
    delivered_at       DATETIME(6)   NULL,
    cancelled_at       DATETIME(6)   NULL,
    created_at         DATETIME(6)   NOT NULL,
    updated_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_orders_number UNIQUE (order_number),
    CONSTRAINT fk_orders_user   FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Order items
CREATE TABLE IF NOT EXISTS order_items (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    order_id           BIGINT        NOT NULL,
    product_id         BIGINT        NOT NULL,
    product_name       VARCHAR(255)  NOT NULL,
    unit_price         DECIMAL(10,2) NOT NULL,
    quantity           INT           NOT NULL,
    item_total         DECIMAL(12,2) NOT NULL,
    first_image_url    VARCHAR(1000) NULL,
    customization_note VARCHAR(500)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_items_order   FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Payments
CREATE TABLE IF NOT EXISTS payments (
    id                  BIGINT                                                                           NOT NULL AUTO_INCREMENT,
    order_id            BIGINT                                                                           NOT NULL,
    user_id             BIGINT                                                                           NOT NULL,
    provider            ENUM('CASHFREE','COD','RAZORPAY')                                                NOT NULL,
    idempotency_key     VARCHAR(100)                                                                     NOT NULL,
    provider_order_id   VARCHAR(120)                                                                     NULL,
    provider_payment_id VARCHAR(120)                                                                     NULL,
    provider_signature  VARCHAR(512)                                                                     NULL,
    amount              DECIMAL(12,2)                                                                    NOT NULL,
    currency            VARCHAR(10)                                                                      NOT NULL,
    status              ENUM('ABANDONED','FAILED','INITIATED','PENDING','REFUNDED','REFUND_PENDING','SUCCESS') NOT NULL,
    attempt_number      INT                                                                              NOT NULL,
    failure_reason      VARCHAR(1000)                                                                    NULL,
    created_at          DATETIME(6)                                                                      NOT NULL,
    updated_at          DATETIME(6)                                                                      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_payments_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_payments_order       FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_payments_user        FOREIGN KEY (user_id)  REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Wishlist items
CREATE TABLE IF NOT EXISTS wishlist_items (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    product_id BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_wishlist_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_wishlist_user         FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_product      FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Product reviews
CREATE TABLE IF NOT EXISTS product_reviews (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    product_id        BIGINT        NOT NULL,
    user_id           BIGINT        NOT NULL,
    rating            INT           NOT NULL,
    title             VARCHAR(120)  NULL,
    comment           VARCHAR(1500) NOT NULL,
    verified_purchase BIT(1)        NOT NULL,
    created_at        DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_user    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Saved delivery address book
CREATE TABLE IF NOT EXISTS saved_addresses (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    label           VARCHAR(40)  NOT NULL,
    recipient_name  VARCHAR(120) NULL,
    phone           VARCHAR(20)  NULL,
    address_line1   VARCHAR(255) NOT NULL,
    address_line2   VARCHAR(255) NULL,
    city            VARCHAR(100) NOT NULL,
    state           VARCHAR(100) NOT NULL,
    postal_code     VARCHAR(20)  NOT NULL,
    country         VARCHAR(100) NOT NULL,
    latitude        DOUBLE       NULL,
    longitude       DOUBLE       NULL,
    accuracy_meters INT          NULL,
    source          VARCHAR(20)  NULL,
    is_default      BIT(1)       NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_saved_addresses_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
