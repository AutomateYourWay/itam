package com.itam.itam.location;

import com.itam.itam.location.dto.LocationRequest;
import com.itam.itam.location.dto.LocationResponse;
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
@RequestMapping("/locations")
@Tag(name = "Locations", description = "Tenant-scoped location management.")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @Operation(summary = "List locations")
    public List<LocationResponse> list() {
        return locationService.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a location")
    public LocationResponse get(@PathVariable UUID id) {
        return locationService.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a location")
    public ResponseEntity<LocationResponse> create(@Valid @RequestBody LocationRequest request) {
        LocationResponse response = locationService.create(request);
        return ResponseEntity.created(URI.create("/api/locations/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a location")
    public LocationResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody LocationRequest request
    ) {
        return locationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a location")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        locationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
