package com.robert.gallery.service;

import com.robert.gallery.api.error.DomainException;
import com.robert.gallery.domain.AdminAuditLog;
import com.robert.gallery.dto.AdminAuditEntry;
import com.robert.gallery.dto.PageResponse;
import com.robert.gallery.repository.AdminAuditLogRepository;
import com.robert.gallery.repository.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;

import java.util.UUID;

@ApplicationScoped
public class AdminAuditService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_PAGE_INDEX = 10_000;

    @Inject
    AdminAuditLogRepository auditLogs;

    @Inject
    UserRepository users;

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void record(String actorSubject, String action, String resourceType, UUID resourceId) {
        UUID actorId;
        try {
            actorId = UUID.fromString(actorSubject);
        } catch (IllegalArgumentException exception) {
            throw new DomainException(Response.Status.UNAUTHORIZED, "error.auth.invalid");
        }
        AdminAuditLog entry = new AdminAuditLog();
        entry.actor = users.findByIdOptional(actorId)
                .orElseThrow(() -> new DomainException(Response.Status.UNAUTHORIZED, "error.auth.invalid"));
        entry.action = action;
        entry.resourceType = resourceType;
        entry.resourceId = resourceId;
        auditLogs.persist(entry);
    }

    @Transactional
    public PageResponse<AdminAuditEntry> list(int page, int size) {
        if (page < 0 || page > MAX_PAGE_INDEX || size < 1 || size > MAX_PAGE_SIZE) {
            throw new DomainException(Response.Status.BAD_REQUEST, "error.pagination.invalid");
        }
        var entries = auditLogs.listPage(page, size).stream().map(AdminAuditEntry::from).toList();
        long total = auditLogs.count();
        return new PageResponse<>(entries, page, size, total, (int) Math.ceil((double) total / size));
    }
}
