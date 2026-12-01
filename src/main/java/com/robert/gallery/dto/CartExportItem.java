package com.robert.gallery.dto;

import java.time.Instant;
import java.util.UUID;

public record CartExportItem(UUID paintingId, String paintingTitle, Instant addedAt) {
}
