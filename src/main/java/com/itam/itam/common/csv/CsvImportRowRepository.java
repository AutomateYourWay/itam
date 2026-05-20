package com.itam.itam.common.csv;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for stored CSV import rows. */
public interface CsvImportRowRepository extends JpaRepository<CsvImportRow, UUID> {

    /** Loads mapped rows for a preview session in original file order. */
    List<CsvImportRow> findAllByImportIdOrderByRowNumberAsc(UUID importId);

    /** Deletes all staged rows for an import session. */
    void deleteAllByImportId(UUID importId);
}
