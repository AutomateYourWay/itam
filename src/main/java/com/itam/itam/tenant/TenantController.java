package com.itam.itam.tenant;

import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/tenants")
@Tag(name = "Tenants", description = "Tenant and company profile management.")
/** REST API for tenant/company profile management. */
public class TenantController {

    private final TenantService tenantService;

    public TenantController(final TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    @Operation(summary = "List tenants")
    /** Returns all tenants in the system. */
    public ApiResponse<List<TenantResponse>> list() {
        return ApiResponse.success(tenantService.list());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a tenant")
    /** Returns a single tenant by UUID. */
    public ApiResponse<TenantResponse> get(@PathVariable final UUID id) {
        return ApiResponse.success(tenantService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a tenant")
    /** Creates a new tenant/company profile. */
    public ResponseEntity<ApiResponse<TenantResponse>> create(
            @Valid @RequestBody final TenantRequest request
    ) {
        final TenantResponse response = tenantService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/tenants/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PostMapping("/signup")
    @Operation(summary = "Sign up a tenant")
    /** Creates a tenant and the tenant's first active admin user. */
    public ResponseEntity<ApiResponse<TenantSignupResponse>> signup(
            @Valid @RequestBody final TenantSignupRequest request
    ) {
        final TenantSignupResponse response = tenantService.signup(request);
        return ResponseEntity.created(URI.create("/api/v1/tenants/" + response.tenant().id()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a tenant")
    /** Replaces editable tenant/company profile fields. */
    public ApiResponse<TenantResponse> update(
            @PathVariable final UUID id,
            @Valid @RequestBody final TenantRequest request
    ) {
        return ApiResponse.success(tenantService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a tenant")
    /** Deletes a tenant and cascades tenant-owned records at the database level. */
    public ResponseEntity<Void> delete(@PathVariable final UUID id) {
        tenantService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
