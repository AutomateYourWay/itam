package com.itam.itam.asset;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.asset.dto.AssetCheckinRequest;
import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetBulkRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/v1/assets")
@Tag(name = "Assets", description = "Tenant-scoped IT asset inventory management.")
public class AssetController {

    private final AssetService assetService;

    public AssetController(final AssetService assetService) {
        this.assetService = assetService;
    }

    /** Returns assets for the current tenant. */
    @GetMapping
    @Operation(summary = "List assets")
    public ApiResponse<List<AssetResponse>> list(
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(assetService.list(authenticatedUser));
    }

    /** Returns an asset by UUID within the current tenant scope. */
    @GetMapping("/{id}")
    @Operation(summary = "Get an asset")
    public ApiResponse<AssetResponse> get(
            @PathVariable final UUID id,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(assetService.get(id, authenticatedUser));
    }

    /** Creates an asset in the current tenant. */
    @PostMapping
    @Operation(summary = "Create an asset")
    public ResponseEntity<ApiResponse<AssetResponse>> create(
            @Valid @RequestBody final AssetRequest request
    ) {
        final AssetResponse response = assetService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/assets/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PostMapping("/bulk")
    @Operation(summary = "Bulk update assets")
    public ApiResponse<List<AssetResponse>> bulk(
            @RequestBody final AssetBulkRequest request,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(assetService.bulk(request, authenticatedUser));
    }

    /** Replaces editable asset fields within the current tenant scope. */
    @PutMapping("/{id}")
    @Operation(summary = "Update an asset")
    public ApiResponse<AssetResponse> update(
            @PathVariable final UUID id,
            @Valid @RequestBody final AssetRequest request
    ) {
        return ApiResponse.success(assetService.update(id, request));
    }

    /** Checks out an available asset to a user until the requested return date. */
    @PostMapping("/{id}/checkout")
    @Operation(summary = "Check out an asset", description = "Checks out an AVAILABLE asset. The checkout start is always the current server time. "
            + "The return timestamp must be after today's UTC date and must not overlap active reservations. "
            + "When reservationId is supplied, the reservation is fulfilled on success.")
    public ApiResponse<AssetResponse> checkout(
            @PathVariable final UUID id,
            @Valid @RequestBody final AssetCheckoutRequest request
    ) {
        return ApiResponse.success(assetService.checkout(id, request));
    }

    /**
     * Checks in a checked-out asset and returns it to available inventory or
     * maintenance.
     */
    @PostMapping("/{id}/checkin")
    @Operation(summary = "Check in an asset", description = "Checks in a CHECKED_OUT asset. GOOD returns it to AVAILABLE; DAMAGED requires notes and moves it to MAINTENANCE.")
    public ApiResponse<AssetResponse> checkin(
            @PathVariable final UUID id,
            @RequestBody(required = false) final AssetCheckinRequest request
    ) {
        return ApiResponse.success(assetService.checkin(id, request));
    }

    /** Deletes an asset from the current tenant scope. */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an asset")
    public ResponseEntity<Void> delete(@PathVariable final UUID id) {
        assetService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
