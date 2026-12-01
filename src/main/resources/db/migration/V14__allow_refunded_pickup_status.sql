ALTER TABLE checkout_orders
    DROP CONSTRAINT ck_checkout_order_pickup_status;

ALTER TABLE checkout_orders
    ADD CONSTRAINT ck_checkout_order_pickup_status
        CHECK (pickup_status IN ('AWAITING_PAYMENT', 'AWAITING_COLLECTION', 'READY_FOR_COLLECTION', 'COLLECTED', 'REFUNDED'));
