-- V10: Back-in-Stock Email Alert Subscriptions
CREATE TABLE IF NOT EXISTS stock_alert_subscriptions (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    product_id    BIGINT       NOT NULL,
    email         VARCHAR(150) NOT NULL,
    customer_name VARCHAR(120) NULL,
    notified      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    DATETIME(6)  NOT NULL,
    notified_at   DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_stock_alert_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    INDEX idx_stock_alert_pending (product_id, notified),
    INDEX idx_stock_alert_email (product_id, email, notified)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
