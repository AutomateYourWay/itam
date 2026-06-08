package com.itam.itam.software;

import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.software.dto.SoftwareCatalogItemResponse;
import com.itam.itam.software.dto.SoftwareComplianceSummaryResponse;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementRequest;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementResponse;
import com.itam.itam.software.dto.SoftwareSavingsProductResponse;
import com.itam.itam.software.dto.SoftwareSavingsSummaryResponse;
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

/** Admin APIs for software catalog, license entitlements, and compliance. */
@RestController
@RequestMapping("/v1")
public class SoftwareController {

    private final SoftwareService softwareService;

    public SoftwareController(final SoftwareService softwareService) {
        this.softwareService = softwareService;
    }

    @GetMapping("/software/catalog")
    public ApiResponse<List<SoftwareCatalogItemResponse>> catalog() {
        return ApiResponse.success(softwareService.catalog());
    }

    @GetMapping("/software/compliance")
    public ApiResponse<SoftwareComplianceSummaryResponse> complianceSummary() {
        return ApiResponse.success(softwareService.complianceSummary());
    }

    @GetMapping("/software/savings/summary")
    public ApiResponse<SoftwareSavingsSummaryResponse> savingsSummary() {
        return ApiResponse.success(softwareService.savingsSummary());
    }

    @GetMapping("/software/savings/products")
    public ApiResponse<List<SoftwareSavingsProductResponse>> savingsProducts() {
        return ApiResponse.success(softwareService.savingsProducts());
    }

    @GetMapping("/software-licenses")
    public ApiResponse<List<SoftwareLicenseEntitlementResponse>> listEntitlements() {
        return ApiResponse.success(softwareService.listEntitlements());
    }

    @GetMapping("/software-licenses/{id}")
    public ApiResponse<SoftwareLicenseEntitlementResponse> getEntitlement(
            @PathVariable final UUID id
    ) {
        return ApiResponse.success(softwareService.getEntitlement(id));
    }

    @PostMapping("/software-licenses")
    public ResponseEntity<ApiResponse<SoftwareLicenseEntitlementResponse>> createEntitlement(
            @Valid @RequestBody final SoftwareLicenseEntitlementRequest request
    ) {
        final SoftwareLicenseEntitlementResponse response = softwareService
                .createEntitlement(request);
        return ResponseEntity.created(URI.create("/api/v1/software-licenses/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/software-licenses/{id}")
    public ApiResponse<SoftwareLicenseEntitlementResponse> updateEntitlement(
            @PathVariable final UUID id,
            @Valid @RequestBody final SoftwareLicenseEntitlementRequest request
    ) {
        return ApiResponse.success(softwareService.updateEntitlement(id, request));
    }

    @DeleteMapping("/software-licenses/{id}")
    public ResponseEntity<Void> deleteEntitlement(@PathVariable final UUID id) {
        softwareService.deleteEntitlement(id);
        return ResponseEntity.noContent().build();
    }
}
