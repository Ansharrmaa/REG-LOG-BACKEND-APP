-- V14: Ensure optional profile fields accept NULL for Admin bootstrap and Google OAuth users
ALTER TABLE users
    MODIFY COLUMN full_name VARCHAR(100) NULL,
    MODIFY COLUMN mobile_number VARCHAR(20) NULL;
