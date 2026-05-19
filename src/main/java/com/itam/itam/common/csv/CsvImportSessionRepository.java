package com.itam.itam.common.csv;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for stored CSV import sessions. */
public interface CsvImportSessionRepository extends JpaRepository<CsvImportSession, UUID> {}
