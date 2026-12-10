CREATE TABLE IF NOT EXISTS account (
    account_number VARCHAR(20) PRIMARY KEY,
    customer_id VARCHAR(20) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    balance BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS withdrawal_order (
    id VARCHAR(24) PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL,
    amount BIGINT NOT NULL,
    beneficiary_document_type VARCHAR(2) NOT NULL,
    beneficiary_document_number VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    collected_at TIMESTAMP NULL,
    code_hash VARCHAR(128) NOT NULL,
    code_salt VARCHAR(64) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_withdrawal_account_created ON withdrawal_order (account_number, created_at, id);

CREATE TABLE IF NOT EXISTS order_sequence (
    sequence_name VARCHAR(40) PRIMARY KEY,
    next_value BIGINT NOT NULL
);
