package com.itam.itam.common.csv;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Filter;

/** Mapped CSV row stored after preview for later commit. */
@Entity
@Table(name = "csv_import_rows")
@EntityListeners(com.itam.itam.common.domain.TenantScopedEntityListener.class)
@Filter(name = TenantScopedEntity.TENANT_FILTER, condition = "tenant_id = :"
        + TenantScopedEntity.TENANT_ID_PARAMETER)
public class CsvImportRow extends TenantScopedEntity {

    @Column(nullable = false)
    private UUID importId;

    @Column(nullable = false)
    private long rowNumber;

    @Lob
    @Column(nullable = false)
    private String valuesJson;

    protected CsvImportRow() {
    }

    public CsvImportRow(final UUID importId, final long rowNumber, final String valuesJson) {
        this.importId = importId;
        this.rowNumber = rowNumber;
        this.valuesJson = valuesJson;
    }

    public long getRowNumber() {
        return rowNumber;
    }

    public String getValuesJson() {
        return valuesJson;
    }
}
