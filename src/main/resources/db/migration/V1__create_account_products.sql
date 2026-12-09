CREATE TABLE account_products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_code VARCHAR(40) NOT NULL,
    name VARCHAR(100) NOT NULL,
    currency char(3) NOT NULL,
    min_opening_amount NUMERIC(19, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_account_products_product_code UNIQUE (product_code),
    CONSTRAINT ck_account_products_currency CHECK (currency = 'INR'),
    CONSTRAINT ck_account_products_min_opening CHECK (min_opening_amount >= 0)
);