package com.itam.itam.common.csv;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.common.csv.dto.CsvCommitResponse;
import com.itam.itam.common.csv.dto.CsvExportRequest;
import com.itam.itam.common.csv.dto.CsvFieldResponse;
import com.itam.itam.common.csv.dto.CsvImportOptions;
import com.itam.itam.common.csv.dto.CsvImportPreviewResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Generic CSV import/export API backed by model adapters. */
@RestController
@RequestMapping("/v1/csv/{model}")
@Tag(name = "CSV Import/Export", description = "Generic CSV workflows for registered models.")
public class CsvTransferController {

    private static final String UUID_PATH_PATTERN = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    private final CsvTransferService csvTransferService;

    public CsvTransferController(final CsvTransferService csvTransferService) {
        this.csvTransferService = csvTransferService;
    }

    @GetMapping("/fields")
    @Operation(summary = "List CSV fields for a model")
    public ApiResponse<List<CsvFieldResponse>> fields(@PathVariable final String model) {
        return ApiResponse.success(csvTransferService.fields(model));
    }

    @PostMapping(value = "/imports/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Preview a CSV import")
    public ApiResponse<CsvImportPreviewResponse> preview(
            @PathVariable final String model,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser,
            @RequestPart("file") final MultipartFile file,
            @Valid @RequestPart("options") final CsvImportOptions options
    ) {
        return ApiResponse.success(
                csvTransferService.preview(model, file, options, authenticatedUser.userId())
        );
    }

    @PostMapping("/imports/{importId:" + UUID_PATH_PATTERN + "}")
    @Operation(summary = "Commit a CSV import")
    public ApiResponse<CsvCommitResponse> commit(
            @PathVariable final String model,
            @PathVariable final UUID importId,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse
                .success(csvTransferService.commit(model, importId, authenticatedUser.userId()));
    }

    @DeleteMapping("/imports/{importId:" + UUID_PATH_PATTERN + "}")
    @Operation(summary = "Cancel a CSV import")
    public ApiResponse<Void> cancel(
            @PathVariable final String model,
            @PathVariable final UUID importId,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        csvTransferService.cancel(model, importId, authenticatedUser.userId());
        return ApiResponse.success(null);
    }

    @PostMapping(value = "/exports", produces = "text/csv")
    @Operation(summary = "Export a model as CSV")
    public ResponseEntity<StreamingResponseBody> export(
            @PathVariable final String model,
            @Valid @RequestBody final CsvExportRequest request
    ) {
        StreamingResponseBody body = out -> csvTransferService.export(model, request, out);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(model + ".csv").build().toString()
                ).contentType(MediaType.parseMediaType("text/csv")).body(body);
    }
}
