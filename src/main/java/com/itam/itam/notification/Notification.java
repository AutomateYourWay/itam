package com.itam.itam.notification;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import java.time.LocalDate;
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

    private String resourceType;

    private UUID resourceId;

    private Integer thresholdDays;

    private LocalDate notificationDate;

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

    public Notification(
            final UUID tenantId,
            final UUID userId,
            final String type,
            final String title,
            final String message,
            final String resourceType,
            final UUID resourceId,
            final Integer thresholdDays,
            final LocalDate notificationDate
    ) {
        this(tenantId, userId, type, title, message);
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.thresholdDays = thresholdDays;
        this.notificationDate = notificationDate;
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

    public String getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public Integer getThresholdDays() {
        return thresholdDays;
    }

    public LocalDate getNotificationDate() {
        return notificationDate;
    }

    public boolean isRead() {
        return read;
    }

    public void markRead() {
        this.read = true;
    }
}
