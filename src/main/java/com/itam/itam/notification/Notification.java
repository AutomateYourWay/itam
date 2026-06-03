package com.itam.itam.notification;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Tenant-scoped actionable notification. */
@Entity
@Table(name = "notifications")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class Notification extends TenantScopedEntity {

    private UUID userId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String title;

    private String message;

    @Column(name = "read", nullable = false)
    private boolean read;

    protected Notification() {
    }

    public Notification(UUID tenantId, UUID userId, String type, String title, String message) {
        assignTenant(tenantId);
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public void markRead() {
        this.read = true;
    }
}
