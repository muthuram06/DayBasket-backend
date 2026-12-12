-- ============================================================
-- DAYBASKET: RECURRING SUBSCRIPTIONS
-- Version: V6
-- ============================================================

-- 1. Customer subscription master table
CREATE TABLE subscriptions (
    id BIGSERIAL PRIMARY KEY,

    customer_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    address_id BIGINT NOT NULL,

    quantity INTEGER NOT NULL
        CHECK (quantity > 0),

    -- MONDAY, TUESDAY, WEDNESDAY, THURSDAY,
    -- FRIDAY, SATURDAY, SUNDAY
    schedule_type VARCHAR(20) NOT NULL
        CHECK (schedule_type IN ('DAILY', 'WEEKLY', 'CUSTOM')),

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'PAUSED', 'CANCELLED')),

    start_date DATE NOT NULL,
    end_date DATE,

    -- Preserve the delivery address selected at subscription time.
    delivery_address TEXT NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_subscription_customer
        FOREIGN KEY (customer_id)
        REFERENCES customers(id),

    CONSTRAINT fk_subscription_product
        FOREIGN KEY (product_id)
        REFERENCES products(id),

    CONSTRAINT fk_subscription_address
        FOREIGN KEY (address_id)
        REFERENCES customer_addresses(id),

    CONSTRAINT chk_subscription_dates
        CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_subscriptions_customer
    ON subscriptions(customer_id);

CREATE INDEX idx_subscriptions_status
    ON subscriptions(status);

CREATE INDEX idx_subscriptions_product
    ON subscriptions(product_id);


-- 2. Selected weekdays for each subscription
CREATE TABLE subscription_days (
    id BIGSERIAL PRIMARY KEY,

    subscription_id BIGINT NOT NULL,

    day_of_week VARCHAR(10) NOT NULL
        CHECK (
            day_of_week IN (
                'MONDAY',
                'TUESDAY',
                'WEDNESDAY',
                'THURSDAY',
                'FRIDAY',
                'SATURDAY',
                'SUNDAY'
            )
        ),

    CONSTRAINT fk_subscription_days_subscription
        FOREIGN KEY (subscription_id)
        REFERENCES subscriptions(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_subscription_day
        UNIQUE (subscription_id, day_of_week)
);


-- 3. Individual scheduled deliveries
CREATE TABLE subscription_deliveries (
    id BIGSERIAL PRIMARY KEY,

    subscription_id BIGINT NOT NULL,

    delivery_date DATE NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (
            status IN (
                'SCHEDULED',
                'GENERATED',
                'SKIPPED',
                'FAILED',
                'CANCELLED'
            )
        ),

    order_id BIGINT,

    failure_reason TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_subscription_delivery_subscription
        FOREIGN KEY (subscription_id)
        REFERENCES subscriptions(id),

    CONSTRAINT fk_subscription_delivery_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id),

    CONSTRAINT uq_subscription_delivery_date
        UNIQUE (subscription_id, delivery_date),

    CONSTRAINT uq_subscription_delivery_order
        UNIQUE (order_id)
);

CREATE INDEX idx_subscription_deliveries_date_status
    ON subscription_deliveries(delivery_date, status);

CREATE INDEX idx_subscription_deliveries_subscription
    ON subscription_deliveries(subscription_id);