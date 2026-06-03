package com.itam.itam.audit;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Persistence access for tenant-scoped audit history. */
public interface AuditLogRepository
        extends
            JpaRepository<AuditLog, UUID>,
            JpaSpecificationExecutor<AuditLog> {

    List<AuditLog> findTop20ByOrderByCreatedAtDesc();
}
