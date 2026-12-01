package com.robert.gallery.repository;

import com.robert.gallery.domain.AdminAuditLog;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class AdminAuditLogRepository implements PanacheRepositoryBase<AdminAuditLog, UUID> {

    public List<AdminAuditLog> listPage(int page, int size) {
        return find("order by createdAt desc, id desc").page(page, size).list();
    }
}
