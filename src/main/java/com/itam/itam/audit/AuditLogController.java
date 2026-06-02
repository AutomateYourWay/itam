package com.itam.itam.audit;

import com.itam.itam.audit.dto.AuditLogResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for tenant-scoped audit history. */
@RestController
@RequestMapping("/v1")
@Tag(name = "Audit Logs", description = "Tenant-scoped administrative and system audit trail.")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(final AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "List audit logs")
    public ApiResponse<List<AuditLogResponse>> list(
            @ParameterObject @ModelAttribute final AuditLogFilter filter
    ) {
        return ApiResponse.success(auditLogService.list(filter));
    }

    @GetMapping("/assets/{assetId}/audit-logs")
    @Operation(summary = "List audit history for an asset")
    public ApiResponse<List<AuditLogResponse>> listForAsset(@PathVariable final UUID assetId) {
        return ApiResponse.success(auditLogService.listForAsset(assetId));
    }
}
