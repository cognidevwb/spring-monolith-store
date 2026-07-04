-- The shared schema. Every domain's tables live here together and are
-- joined freely by foreign key. Decomposition to database-per-service
-- means cutting these FKs (customer_id, product_id, order_id) into
-- service API calls + an event backbone for the cross-context writes.

CREATE TABLE customer (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(200) NOT NULL,
    email          VARCHAR(200) NOT NULL UNIQUE,
    credit_balance NUMERIC(12,2) NOT NULL DEFAULT 0
);

CREATE TABLE product (
    id             BIGSERIAL PRIMARY KEY,
    sku            VARCHAR(64) NOT NULL UNIQUE,
    name           VARCHAR(200) NOT NULL,
    price          NUMERIC(12,2) NOT NULL,
    stock_quantity INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE orders (
    id           BIGSERIAL PRIMARY KEY,
    customer_id  BIGINT NOT NULL REFERENCES customer(id),   -- ordering -> customer
    status       VARCHAR(32) NOT NULL,
    total_amount NUMERIC(12,2) NOT NULL,
    placed_at    TIMESTAMP NOT NULL
);

CREATE TABLE order_line (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT NOT NULL REFERENCES orders(id),        -- line -> order
    product_id BIGINT NOT NULL REFERENCES product(id),       -- ordering -> catalog
    quantity   INTEGER NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL
);

CREATE TABLE payment (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT NOT NULL REFERENCES orders(id),        -- payment -> ordering
    amount     NUMERIC(12,2) NOT NULL,
    status     VARCHAR(32) NOT NULL,
    charged_at TIMESTAMP NOT NULL
);
