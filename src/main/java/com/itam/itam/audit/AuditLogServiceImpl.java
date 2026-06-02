package com.itam.itam.audit;

import com.itam.itam.audit.dto.AuditLogResponse;
import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.common.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Default audit log service backed by tenant-scoped immutable rows. */
@Service
@Transactional(readOnly = true)
public class AuditLogServiceImpl implements AuditLogService {

    private static final int RESOURCE_NAME_MAX_LENGTH = 255;
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditLogServiceImpl(
            final AuditLogRepository auditLogRepository,
            final ObjectMapper objectMapper
    ) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<AuditLogResponse> list(final AuditLogFilter filter) {
        return auditLogRepository.findAll(
                AuditLogSpecifications.from(filter),
                Sort.by(Sort.Direction.DESC, "createdAt")
        ).stream().map(AuditLogResponse::from).toList();
    }

    @Override
    public List<AuditLogResponse> listForAsset(final UUID assetId) {
        return auditLogRepository.findAll(
                AuditLogSpecifications.resource(AuditResourceType.ASSET, assetId),
                Sort.by(Sort.Direction.DESC, "createdAt")
        ).stream().map(AuditLogResponse::from).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void log(
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final Object oldValues,
            final Object newValues
    ) {
        final AuthenticatedUser authenticatedUser = currentUser();
        final UUID tenantId = authenticatedUser == null
                ? TenantContext.requireTenantId()
                : authenticatedUser.tenantId();
        final UUID userId = authenticatedUser == null ? null : authenticatedUser.userId();
        final AuditActorType actorType = authenticatedUser == null
                ? AuditActorType.SYSTEM
                : AuditActorType.USER;
        save(
                tenantId,
                userId,
                actorType,
                action,
                resourceType,
                resourceId,
                resourceName,
                oldValues,
                newValues
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void logSystem(
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final Object oldValues,
            final Object newValues
    ) {
        save(
                TenantContext.requireTenantId(),
                null,
                AuditActorType.SYSTEM,
                action,
                resourceType,
                resourceId,
                resourceName,
                oldValues,
                newValues
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void logAgent(
            final UUID tenantId,
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final Object oldValues,
            final Object newValues
    ) {
        save(
                tenantId,
                null,
                AuditActorType.AGENT,
                action,
                resourceType,
                resourceId,
                resourceName,
                oldValues,
                newValues
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void logUser(
            final UUID tenantId,
            final UUID userId,
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final Object oldValues,
            final Object newValues
    ) {
        save(
                tenantId,
                userId,
                AuditActorType.USER,
                action,
                resourceType,
                resourceId,
                resourceName,
                oldValues,
                newValues
        );
    }

    private void save(
            final UUID tenantId,
            final UUID userId,
            final AuditActorType actorType,
            final AuditAction action,
            final AuditResourceType resourceType,
            final UUID resourceId,
            final String resourceName,
            final Object oldValues,
            final Object newValues
    ) {
        final RequestMetadata requestMetadata = requestMetadata();
        auditLogRepository.save(
                new AuditLog(
                        tenantId,
                        userId,
                        actorType,
                        action,
                        resourceType,
                        resourceId,
                        truncate(resourceName),
                        writeJson(oldValues),
                        writeJson(newValues),
                        requestMetadata.ipAddress(),
                        requestMetadata.userAgent()
                )
        );
    }

    private AuthenticatedUser currentUser() {
        final Authentication authentication = SecurityContextHolder.getContext()
                .getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return null;
        }
        return user;
    }

    private String writeJson(final Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            return "{\"serialization_error\":\"Unable to serialize audit value\"}";
        }
    }

    private RequestMetadata requestMetadata() {
        if (!(RequestContextHolder
                .getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return new RequestMetadata(null, null);
        }
        final HttpServletRequest request = attributes.getRequest();
        final String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
        final String ipAddress = forwardedFor == null || forwardedFor.isBlank()
                ? request.getRemoteAddr()
                : forwardedFor.split(",")[0].trim();
        return new RequestMetadata(ipAddress, request.getHeader("User-Agent"));
    }

    private String truncate(final String value) {
        if (value == null || value.length() <= RESOURCE_NAME_MAX_LENGTH) {
            return value;
        }
        return value.substring(0, RESOURCE_NAME_MAX_LENGTH);
    }

    private record RequestMetadata(String ipAddress, String userAgent) {}
}
