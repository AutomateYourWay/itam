package com.itam.itam.vendor;

import com.itam.itam.vendor.dto.VendorRequest;
import com.itam.itam.vendor.dto.VendorResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant vendor management. */
public interface VendorService {

    List<VendorResponse> list();

    VendorResponse get(UUID id);

    VendorResponse create(VendorRequest request);

    VendorResponse update(UUID id, VendorRequest request);

    void delete(UUID id);
}
