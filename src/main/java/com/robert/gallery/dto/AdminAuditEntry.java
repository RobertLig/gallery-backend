package com.robert.gallery.dto;

import com.robert.gallery.domain.AdminAuditLog;

import java.time.Instant;
import java.util.UUID;

public record AdminAuditEntry(
        UUID id,
        UUID actorUserId,
        String actorName,
        String action,
        String resourceType,
        UUID resourceId,
        Instant createdAt
) {
    public static AdminAuditEntry from(AdminAuditLog entry) {
        return new AdminAuditEntry(
                entry.id,
                entry.actor == null ? null : entry.actor.id,
                entry.actor == null ? null : entry.actor.displayName,
                entry.action,
                entry.resourceType,
                entry.resourceId,
                entry.createdAt
        );
    }
}
