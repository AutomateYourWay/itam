package com.itam.itam.common.csv;

import com.itam.itam.common.csv.dto.CsvCommitResponse;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvFieldResponse;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.csv.dto.CsvImportPreviewResponse;
import java.io.OutputStream;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

/** Service contract for generic CSV import/export workflows. */
public interface CsvTransferService {

    /** Lists the import/export fields supported for a model. */
    List<CsvFieldResponse> fields(String model);

    /** Parses, validates, previews, and stages valid CSV rows for a user/model. */
    <T> CsvImportPreviewResponse preview(
            String model,
            MultipartFile file,
            CsvImportOptions options,
            UUID userId
    );

    /** Commits staged rows for a user/model import. */
    <T> CsvCommitResponse commit(String model, UUID importId, UUID userId);

    /** Cancels and deletes staged rows for a user/model import. */
    void cancel(String model, UUID importId, UUID userId);

    /** Streams a CSV export for selected model fields. */
    <T> void export(String model, CsvExportRequest request, OutputStream out);
}
