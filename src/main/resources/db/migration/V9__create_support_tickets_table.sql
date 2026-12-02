-- V9: Customer Concierge & Support Tickets
CREATE TABLE IF NOT EXISTS support_tickets (
    id             BIGINT                                NOT NULL AUTO_INCREMENT,
    ticket_number  VARCHAR(32)                           NOT NULL,
    user_id        BIGINT                                NOT NULL,
    customer_name  VARCHAR(120)                          NOT NULL,
    customer_email VARCHAR(150)                          NOT NULL,
    order_number   VARCHAR(40)                           NULL,
    category       VARCHAR(40)                           NOT NULL,
    subject        VARCHAR(200)                          NOT NULL,
    message        TEXT                                  NOT NULL,
    status         ENUM('OPEN', 'IN_PROGRESS', 'RESOLVED') NOT NULL,
    admin_reply    TEXT                                  NULL,
    replied_by     VARCHAR(100)                          NULL,
    replied_at     DATETIME(6)                           NULL,
    created_at     DATETIME(6)                           NOT NULL,
    updated_at     DATETIME(6)                           NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_support_ticket_number UNIQUE (ticket_number),
    CONSTRAINT fk_support_tickets_user  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
