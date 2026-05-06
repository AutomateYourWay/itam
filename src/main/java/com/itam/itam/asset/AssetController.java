package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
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
@RequestMapping("/assets")
@Tag(name = "Assets", description = "Tenant-scoped IT asset inventory management.")
/** REST API for tenant-scoped asset inventory operations. */
public class AssetController {

  private final AssetService assetService;

  public AssetController(AssetService assetService) {
    this.assetService = assetService;
  }

  @GetMapping
  @Operation(summary = "List assets")
  /** Returns assets for the current tenant. */
  public List<AssetResponse> list() {
    return assetService.list();
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get an asset")
  /** Returns an asset by UUID within the current tenant scope. */
  public AssetResponse get(@PathVariable UUID id) {
    return assetService.get(id);
  }

  @PostMapping
  @Operation(summary = "Create an asset")
  /** Creates an asset in the current tenant. */
  public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
    AssetResponse response = assetService.create(request);
    return ResponseEntity.created(URI.create("/api/assets/" + response.id())).body(response);
  }

  @PutMapping("/{id}")
  @Operation(summary = "Update an asset")
  /** Replaces editable asset fields within the current tenant scope. */
  public AssetResponse update(@PathVariable UUID id, @Valid @RequestBody AssetRequest request) {
    return assetService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete an asset")
  /** Deletes an asset from the current tenant scope. */
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    assetService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
