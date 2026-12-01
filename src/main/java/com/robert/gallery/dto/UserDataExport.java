package com.robert.gallery.dto;

import java.time.Instant;
import java.util.List;

public record UserDataExport(
        Instant exportedAt,
        UserResponse profile,
        List<OrderHistoryResponse> orders,
        List<BidHistoryExport> bids,
        List<CartExportItem> cart
) {
    public UserDataExport {
        orders = List.copyOf(orders);
        bids = List.copyOf(bids);
        cart = List.copyOf(cart);
    }
}
