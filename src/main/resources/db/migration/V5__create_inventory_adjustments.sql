CREATE TABLE inventory_adjustments (
    id BIGSERIAL PRIMARY KEY,

    product_id BIGINT,
    product_name VARCHAR(200) NOT NULL,
    product_sku VARCHAR(100),

    adjustment_type VARCHAR(30) NOT NULL
        CHECK (
            adjustment_type IN (
                'ADD',
                'REMOVE',
                'ORDER_CANCELLED'
            )
        ),

    quantity INTEGER NOT NULL
        CHECK (quantity > 0),

    previous_stock INTEGER NOT NULL
        CHECK (previous_stock >= 0),

    new_stock INTEGER NOT NULL
        CHECK (new_stock >= 0),

    reason TEXT NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_inventory_adjustment_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE SET NULL
);

CREATE INDEX idx_inventory_adjustments_product
    ON inventory_adjustments(product_id);

CREATE INDEX idx_inventory_adjustments_created
    ON inventory_adjustments(created_at DESC);