package com.itam.itam.vendor;

import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.vendor.dto.VendorRequest;
import com.itam.itam.vendor.dto.VendorResponse;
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

/** REST API for simple tenant vendor management. */
@RestController
@RequestMapping("/v1/vendors")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(final VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    public ApiResponse<List<VendorResponse>> list() {
        return ApiResponse.success(vendorService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<VendorResponse> get(@PathVariable final UUID id) {
        return ApiResponse.success(vendorService.get(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VendorResponse>> create(
            @Valid @RequestBody final VendorRequest request
    ) {
        final VendorResponse response = vendorService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/vendors/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    public ApiResponse<VendorResponse> update(
            @PathVariable final UUID id,
            @Valid @RequestBody final VendorRequest request
    ) {
        return ApiResponse.success(vendorService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable final UUID id) {
        vendorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
