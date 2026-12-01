ALTER TABLE checkout_orders
    ADD COLUMN stripe_refund_id VARCHAR(255) UNIQUE;

ALTER TABLE checkout_orders
    ADD COLUMN stripe_refund_request_key VARCHAR(80);

ALTER TABLE checkout_orders
    DROP CONSTRAINT ck_checkout_order_status;

ALTER TABLE checkout_orders
    ADD CONSTRAINT ck_checkout_order_status
        CHECK (status IN ('PENDING_PAYMENT', 'ASYNC_PAYMENT_PENDING', 'PAID', 'REFUND_PENDING', 'REFUNDED', 'EXPIRED', 'FAILED'));
