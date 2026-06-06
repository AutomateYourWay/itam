package com.itam.itam.location;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.location.dto.LocationRequest;
import com.itam.itam.location.dto.LocationResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default location service implementation with tenant-scoped repository access.
 */
@Service
@Transactional(readOnly = true)
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final AuditLogService auditLogService;

    public LocationServiceImpl(
            final LocationRepository locationRepository,
            final AuditLogService auditLogService
    ) {
        this.locationRepository = locationRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    public List<LocationResponse> list() {
        return locationRepository.findAllByOrderByNameAsc().stream().map(LocationResponse::from)
                .toList();
    }

    @Override
    public LocationResponse get(UUID id) {
        return LocationResponse.from(findLocation(id));
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        ensureParentExists(request.parentLocationId());
        Location location = new Location(request.name());
        apply(location, request);
        final LocationResponse response = LocationResponse.from(locationRepository.save(location));
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.LOCATION,
                response.id(),
                response.name(),
                null,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public LocationResponse update(UUID id, LocationRequest request) {
        Location location = findLocation(id);
        final LocationResponse oldValues = LocationResponse.from(location);
        if (id.equals(request.parentLocationId())) {
            throw new BadRequestException("A location cannot be its own parent");
        }
        ensureParentExists(request.parentLocationId());
        apply(location, request);
        final LocationResponse response = LocationResponse.from(location);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.LOCATION,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        final Location location = findLocation(id);
        final LocationResponse oldValues = LocationResponse.from(location);
        locationRepository.delete(location);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.LOCATION,
                oldValues.id(),
                oldValues.name(),
                oldValues,
                null
        );
    }

    private Location findLocation(UUID id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found: " + id));
    }

    private void ensureParentExists(UUID parentLocationId) {
        if (parentLocationId != null && !locationRepository.existsById(parentLocationId)) {
            throw new ResourceNotFoundException("Parent location not found: " + parentLocationId);
        }
    }

    private void apply(Location location, LocationRequest request) {
        location.update(
                request.name(),
                request.address(),
                request.city(),
                request.zip(),
                request.country(),
                request.parentLocationId()
        );
    }
}
