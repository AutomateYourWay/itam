package com.itam.itam.vendor;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.vendor.dto.VendorRequest;
import com.itam.itam.vendor.dto.VendorResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default tenant-scoped vendor service. */
@Service
@Transactional(readOnly = true)
public class VendorServiceImpl implements VendorService {

    private final VendorRepository vendorRepository;

    public VendorServiceImpl(final VendorRepository vendorRepository) {
        this.vendorRepository = vendorRepository;
    }

    @Override
    public List<VendorResponse> list() {
        return vendorRepository.findAllByOrderByNameAsc().stream().map(VendorResponse::from)
                .toList();
    }

    @Override
    public VendorResponse get(final UUID id) {
        return VendorResponse.from(findVendor(id));
    }

    @Override
    @Transactional
    public VendorResponse create(final VendorRequest request) {
        ensureNameAvailable(request.name(), null);
        final Vendor vendor = new Vendor(request.name());
        apply(vendor, request);
        return VendorResponse.from(vendorRepository.save(vendor));
    }

    @Override
    @Transactional
    public VendorResponse update(final UUID id, final VendorRequest request) {
        final Vendor vendor = findVendor(id);
        ensureNameAvailable(request.name(), id);
        apply(vendor, request);
        return VendorResponse.from(vendor);
    }

    @Override
    @Transactional
    public void delete(final UUID id) {
        vendorRepository.delete(findVendor(id));
    }

    private Vendor findVendor(final UUID id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found: " + id));
    }

    private void ensureNameAvailable(final String name, final UUID currentVendorId) {
        final boolean taken = currentVendorId == null
                ? vendorRepository.existsByNameIgnoreCase(name)
                : vendorRepository.existsByNameIgnoreCaseAndIdNot(name, currentVendorId);
        if (taken) {
            throw new ConflictException("Vendor name is already in use for this tenant");
        }
    }

    private void apply(final Vendor vendor, final VendorRequest request) {
        vendor.update(
                request.name(),
                request.website(),
                request.contactEmail(),
                request.contactPhone()
        );
    }
}
