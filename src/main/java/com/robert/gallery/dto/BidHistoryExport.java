package com.robert.gallery.dto;

import java.time.Instant;
import java.util.UUID;

public record BidHistoryExport(UUID auctionId, String paintingTitle, long amountMinor, Instant placedAt) {
}
