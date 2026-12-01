package com.robert.gallery.service;

import java.util.UUID;

public record RefundDraft(UUID orderId, String stripeSessionId, String idempotencyKey) {
}
