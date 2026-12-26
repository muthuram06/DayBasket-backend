-- ============================================================
-- DAYBASKET: DELIVERY PARTNER EARNINGS AND PAYMENTS
-- Version: V7
-- Default earning rate: INR 40 per completed delivery
-- ============================================================

-- 1. Partner earning rate configuration
-- One row per partner. Existing partners receive the default
-- rate automatically when their first delivery is completed.

CREATE TABLE partner_earning_rates (
    id BIGSERIAL PRIMARY KEY,

    partner_user_id BIGINT NOT NULL UNIQUE,

    earning_rate NUMERIC(12, 2) NOT NULL DEFAULT 40.00
        CHECK (earning_rate >= 0),

    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_partner_earning_rate_user
        FOREIGN KEY (partner_user_id)
        REFERENCES users(id)
);

-- 2. Individual delivery earnings
-- One earning entry per successfully delivered order.
-- The rate and amount are snapshots, so future rate changes
-- will not alter previously earned amounts.

CREATE TABLE partner_earnings (
    id BIGSERIAL PRIMARY KEY,

    partner_user_id BIGINT NOT NULL,

    order_id BIGINT NOT NULL UNIQUE,

    earning_rate NUMERIC(12, 2) NOT NULL
        CHECK (earning_rate >= 0),

    earning_amount NUMERIC(12, 2) NOT NULL
        CHECK (earning_amount >= 0),

    earned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_partner_earnings_user
        FOREIGN KEY (partner_user_id)
        REFERENCES users(id),

    CONSTRAINT fk_partner_earnings_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
);

CREATE INDEX idx_partner_earnings_partner
    ON partner_earnings(partner_user_id);

CREATE INDEX idx_partner_earnings_date
    ON partner_earnings(earned_at);

-- 3. Payments made to delivery partners
-- Supports full and partial payments.
-- Payment recording is separate from earning generation.

CREATE TABLE partner_payments (
    id BIGSERIAL PRIMARY KEY,

    partner_user_id BIGINT NOT NULL,

    amount NUMERIC(12, 2) NOT NULL
        CHECK (amount > 0),

    payment_method VARCHAR(30) NOT NULL
        CHECK (
            payment_method IN (
                'UPI',
                'BANK_TRANSFER',
                'CASH',
                'OTHER'
            )
        ),

    reference_number VARCHAR(150),

    notes TEXT,

    paid_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    recorded_by BIGINT,

    CONSTRAINT fk_partner_payments_user
        FOREIGN KEY (partner_user_id)
        REFERENCES users(id),

    CONSTRAINT fk_partner_payments_admin
        FOREIGN KEY (recorded_by)
        REFERENCES users(id)
);

CREATE INDEX idx_partner_payments_partner
    ON partner_payments(partner_user_id);

CREATE INDEX idx_partner_payments_date
    ON partner_payments(paid_at);

-- ============================================================
-- END V7
-- ============================================================