package com.itam.itam.audit;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/**
 * Tenant-scoped immutable audit event for administrative and system actions.
 */
@Entity
@Table(name = "audit_logs")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class AuditLog extends TenantScopedEntity {

    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditActorType actorType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditResourceType resourceType;

    private UUID resourceId;

    private String resourceName;

    @Column(columnDefinition = "TEXT")
    private String oldValues;

    @Column(columnDefinition = "TEXT")
    private String newValues;

    private String ipAddress;

    @Column(columnDefinition = "TEXT")
    private String userAgent;

    protected AuditLog() {
    }

    public AuditLog(
            final UUID tenantId,
            final UUID userId,
            final AuditActorType actorType,
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final String oldValues,
            final String newValues,
            final String ipAddress,
            final String userAgent
    ) {
        assignTenant(tenantId);
        this.userId = userId;
        this.actorType = actorType;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.oldValues = oldValues;
        this.newValues = newValues;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    public UUID getUserId() {
        return userId;
    }

    public AuditActorType getActorType() {
        return actorType;
    }

    public AuditAction getAction() {
        return action;
    }

    public AuditResourceType getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public String getOldValues() {
        return oldValues;
    }

    public String getNewValues() {
        return newValues;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }
}
