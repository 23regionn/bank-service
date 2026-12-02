--liquibase formatted sql

--changeset bank:1-init-schema
-- "user" is a reserved word in PostgreSQL, so the table is called "users"
CREATE TABLE users
(
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(500) NOT NULL,
    date_of_birth DATE,
    password      VARCHAR(500) NOT NULL
);

CREATE INDEX idx_users_name ON users (name varchar_pattern_ops);
CREATE INDEX idx_users_date_of_birth ON users (date_of_birth);

CREATE TABLE account
(
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT         NOT NULL UNIQUE REFERENCES users (id),
    balance         NUMERIC(19, 2) NOT NULL,
    initial_balance NUMERIC(19, 2) NOT NULL,
    CONSTRAINT chk_account_balance_non_negative CHECK (balance >= 0),
    CONSTRAINT chk_account_initial_balance_non_negative CHECK (initial_balance >= 0)
);

CREATE TABLE email_data
(
    id      BIGSERIAL PRIMARY KEY,
    user_id BIGINT       NOT NULL REFERENCES users (id),
    email   VARCHAR(200) NOT NULL UNIQUE
);

CREATE INDEX idx_email_data_user_id ON email_data (user_id);

CREATE TABLE phone_data
(
    id      BIGSERIAL PRIMARY KEY,
    user_id BIGINT      NOT NULL REFERENCES users (id),
    phone   VARCHAR(13) NOT NULL UNIQUE
);

CREATE INDEX idx_phone_data_user_id ON phone_data (user_id);

CREATE TABLE shedlock
(
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
