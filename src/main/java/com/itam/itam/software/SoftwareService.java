package com.itam.itam.software;

import com.itam.itam.software.dto.SoftwareCatalogItemResponse;
import com.itam.itam.software.dto.SoftwareComplianceSummaryResponse;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementRequest;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementResponse;
import com.itam.itam.software.dto.SoftwareSavingsProductResponse;
import com.itam.itam.software.dto.SoftwareSavingsSummaryResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant software asset management use cases. */
public interface SoftwareService {

    List<SoftwareCatalogItemResponse> catalog();

    SoftwareComplianceSummaryResponse complianceSummary();

    SoftwareSavingsSummaryResponse savingsSummary();

    List<SoftwareSavingsProductResponse> savingsProducts();

    List<SoftwareLicenseEntitlementResponse> listEntitlements();

    SoftwareLicenseEntitlementResponse getEntitlement(final UUID id);

    SoftwareLicenseEntitlementResponse createEntitlement(
            final SoftwareLicenseEntitlementRequest request
    );

    SoftwareLicenseEntitlementResponse updateEntitlement(
            final UUID id,
            final SoftwareLicenseEntitlementRequest request
    );

    void deleteEntitlement(final UUID id);
}
