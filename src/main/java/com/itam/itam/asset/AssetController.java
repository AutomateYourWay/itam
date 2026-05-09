package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetCheckoutRequest;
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

/** REST API for tenant-scoped asset inventory operations. */
@RestController
@RequestMapping("/assets")
@Tag(name = "Assets", description = "Tenant-scoped IT asset inventory management.")
public class AssetController {

  private final AssetService assetService;

  public AssetController(AssetService assetService) {
    this.assetService = assetService;
  }

  /** Returns assets for the current tenant. */
  @GetMapping
  @Operation(summary = "List assets")
  public List<AssetResponse> list() {
    return assetService.list();
  }

  /** Returns an asset by UUID within the current tenant scope. */
  @GetMapping("/{id}")
  @Operation(summary = "Get an asset")
  public AssetResponse get(@PathVariable UUID id) {
    return assetService.get(id);
  }

  /** Creates an asset in the current tenant. */
  @PostMapping
  @Operation(summary = "Create an asset")
  public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
    AssetResponse response = assetService.create(request);
    return ResponseEntity.created(URI.create("/api/assets/" + response.id())).body(response);
  }

  /** Replaces editable asset fields within the current tenant scope. */
  @PutMapping("/{id}")
  @Operation(summary = "Update an asset")
  public AssetResponse update(@PathVariable UUID id, @Valid @RequestBody AssetRequest request) {
    return assetService.update(id, request);
  }

  /** Checks out an available or reserved asset to a user for a time window. */
  @PostMapping("/{id}/checkout")
  @Operation(summary = "Check out an asset")
  public AssetResponse checkout(
      @PathVariable UUID id, @Valid @RequestBody AssetCheckoutRequest request) {
    return assetService.checkout(id, request);
  }

  /** Checks in a checked-out asset and returns it to available inventory. */
  @PostMapping("/{id}/checkin")
  @Operation(summary = "Check in an asset")
  public AssetResponse checkin(@PathVariable UUID id) {
    return assetService.checkin(id);
  }

  /** Deletes an asset from the current tenant scope. */
  @DeleteMapping("/{id}")
  @Operation(summary = "Delete an asset")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    assetService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
