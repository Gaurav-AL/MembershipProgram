CREATE TABLE plans (
    id BIGSERIAL PRIMARY KEY ,
    plan_type VARCHAR(50) NOT NULL,
    plan_tier VARCHAR(50) NOT NULL,
    plan_price INT NOT NULL
);

CREATE TABLE plan_benefits (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGSERIAL REFERENCES plans(id),
    item_name VARCHAR(255),
    discount_percent FLOAT
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    age INT,
    email VARCHAR(255) NOT NULL,
    contact VARCHAR(255) NOT NULL,
    user_role VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_active_date TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    expired_at DATE,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_membership_info (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    member_status VARCHAR(50) NOT NULL,
    member_tier   VARCHAR(50) NOT NULL,
    plan_tier     VARCHAR(50) NOT NULL,
    plan_type     VARCHAR(50) NOT NULL,
    expiry_date   DATE,
    last_active   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


CREATE TABLE membership_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    from_tier VARCHAR(30) NOT NULL,
    to_tier   VARCHAR(30) NOT NULL,
    amount_paid INTEGER NOT NULL,
    plan_type VARCHAR(30) NOT NULL,
    transaction_reason VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


CREATE TABLE tier_benefits (
    id BIGSERIAL PRIMARY KEY ,
    member_tier VARCHAR(50),
    benefit VARCHAR(255)
);

CREATE TABLE idempotency_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key VARCHAR(255) NOT NULL,
    operation VARCHAR(255) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    resource_id UUID,
    status VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_idempotency_key_operation
        UNIQUE (idempotency_key, operation)
);

CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    order_amount NUMERIC(19, 4),
    order_date_time TIMESTAMP,
    product_id UUID NOT NULL
);

CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_name TEXT NOT NULL,
    product_amount NUMERIC(19, 4) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);


CREATE TABLE orders_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    order_id UUID NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    order_transaction_type TEXT,
    created_at TIMESTAMP NOT NULL
);




ALTER TABLE idempotency_keys
ADD CONSTRAINT uq_idempotency UNIQUE (idempotency_key, operation);


CREATE INDEX idx_idempotency_key ON idempotency_keys(idempotency_key);
CREATE INDEX idx_request_hash ON idempotency_keys(request_hash);
CREATE INDEX idx_users_contact ON users (contact);








