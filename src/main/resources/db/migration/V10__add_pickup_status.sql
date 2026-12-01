ALTER TABLE checkout_orders
    ADD COLUMN pickup_status VARCHAR(32) NOT NULL DEFAULT 'AWAITING_PAYMENT';

UPDATE checkout_orders
SET pickup_status = 'AWAITING_COLLECTION'
WHERE status = 'PAID';

ALTER TABLE checkout_orders
    ADD CONSTRAINT ck_checkout_order_pickup_status
        CHECK (pickup_status IN ('AWAITING_PAYMENT', 'AWAITING_COLLECTION', 'READY_FOR_COLLECTION', 'COLLECTED'));
