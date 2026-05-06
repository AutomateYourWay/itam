package com.itam.itam.tenant;

import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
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
@RequestMapping("/tenants")
@Tag(name = "Tenants", description = "Tenant and company profile management.")
public class TenantController {

  private final TenantService tenantService;

  public TenantController(TenantService tenantService) {
    this.tenantService = tenantService;
  }

  @GetMapping
  @Operation(summary = "List tenants")
  public List<TenantResponse> list() {
    return tenantService.list();
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get a tenant")
  public TenantResponse get(@PathVariable UUID id) {
    return tenantService.get(id);
  }

  @PostMapping
  @Operation(summary = "Create a tenant")
  public ResponseEntity<TenantResponse> create(@Valid @RequestBody TenantRequest request) {
    TenantResponse response = tenantService.create(request);
    return ResponseEntity.created(URI.create("/api/tenants/" + response.id())).body(response);
  }

  @PutMapping("/{id}")
  @Operation(summary = "Update a tenant")
  public TenantResponse update(@PathVariable UUID id, @Valid @RequestBody TenantRequest request) {
    return tenantService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete a tenant")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    tenantService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
