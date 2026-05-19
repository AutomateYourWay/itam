package com.itam.itam.common.csv;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/**
 * Stored CSV preview that can later be committed without re-uploading the file.
 */
@Entity
@Table(name = "csv_import_sessions")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class CsvImportSession extends TenantScopedEntity {

    @Column(nullable = false, length = 80)
    private String model;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CsvImportSessionStatus status;

    @Column(nullable = false)
    private long totalRows;

    @Column(nullable = false)
    private long validRows;

    @Column(nullable = false)
    private long invalidRows;

    @Column(nullable = false)
    private Instant expiresAt;

    protected CsvImportSession() {
    }

    public CsvImportSession(
            final String model,
            final UUID userId,
            final long totalRows,
            final long validRows,
            final long invalidRows,
            final Instant expiresAt
    ) {
        this.model = model;
        this.userId = userId;
        this.status = CsvImportSessionStatus.PREVIEWED;
        this.totalRows = totalRows;
        this.validRows = validRows;
        this.invalidRows = invalidRows;
        this.expiresAt = expiresAt;
    }

    public String getModel() {
        return model;
    }

    public UUID getUserId() {
        return userId;
    }

    public CsvImportSessionStatus getStatus() {
        return status;
    }

    public long getTotalRows() {
        return totalRows;
    }

    public long getInvalidRows() {
        return invalidRows;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void updateCounts(final long validRows, final long invalidRows) {
        this.validRows = validRows;
        this.invalidRows = invalidRows;
    }

    public void markCommitted() {
        status = CsvImportSessionStatus.COMMITTED;
    }
}
