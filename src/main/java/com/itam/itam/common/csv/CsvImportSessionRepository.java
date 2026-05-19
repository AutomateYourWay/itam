package com.itam.itam.common.csv;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for stored CSV import sessions. */
public interface CsvImportSessionRepository extends JpaRepository<CsvImportSession, UUID> {

    /** Finds active import sessions for a user/model in the current tenant. */
    List<CsvImportSession> findAllByModelAndUserIdAndStatus(
            String model,
            UUID userId,
            CsvImportSessionStatus status
    );
}
