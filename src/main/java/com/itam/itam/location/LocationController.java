package com.itam.itam.location;

import com.itam.itam.location.dto.LocationRequest;
import com.itam.itam.location.dto.LocationResponse;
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

/** REST API for tenant-scoped location management. */
@RestController
@RequestMapping("/v1/locations")
@Tag(name = "Locations", description = "Tenant-scoped location management.")
public class LocationController {

    private final LocationService locationService;

    public LocationController(final LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @Operation(summary = "List locations")
    public ApiResponse<List<LocationResponse>> list() {
        return ApiResponse.success(locationService.list());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a location")
    public ApiResponse<LocationResponse> get(@PathVariable final UUID id) {
        return ApiResponse.success(locationService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a location")
    public ResponseEntity<ApiResponse<LocationResponse>> create(
            @Valid @RequestBody final LocationRequest request
    ) {
        final LocationResponse response = locationService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/locations/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a location")
    public ApiResponse<LocationResponse> update(
            @PathVariable final UUID id,
            @Valid @RequestBody final LocationRequest request
    ) {
        return ApiResponse.success(locationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a location")
    public ResponseEntity<Void> delete(@PathVariable final UUID id) {
        locationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
