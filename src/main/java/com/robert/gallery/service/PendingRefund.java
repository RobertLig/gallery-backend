package com.robert.gallery.service;

import java.util.UUID;

public record PendingRefund(UUID orderId, String stripeRefundId) {
}
