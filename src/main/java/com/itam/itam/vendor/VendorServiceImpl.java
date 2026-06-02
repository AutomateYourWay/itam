package com.itam.itam.vendor;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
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
    private final AuditLogService auditLogService;

    public VendorServiceImpl(
            final VendorRepository vendorRepository,
            final AuditLogService auditLogService
    ) {
        this.vendorRepository = vendorRepository;
        this.auditLogService = auditLogService;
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
        final VendorResponse response = VendorResponse.from(vendorRepository.save(vendor));
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.VENDOR,
                response.id(),
                response.name(),
                null,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public VendorResponse update(final UUID id, final VendorRequest request) {
        final Vendor vendor = findVendor(id);
        final VendorResponse oldValues = VendorResponse.from(vendor);
        ensureNameAvailable(request.name(), id);
        apply(vendor, request);
        final VendorResponse response = VendorResponse.from(vendor);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.VENDOR,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public void delete(final UUID id) {
        final Vendor vendor = findVendor(id);
        final VendorResponse oldValues = VendorResponse.from(vendor);
        vendorRepository.delete(vendor);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.VENDOR,
                oldValues.id(),
                oldValues.name(),
                oldValues,
                null
        );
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
