package com.itam.itam.location;

import com.itam.itam.location.dto.LocationRequest;
import com.itam.itam.location.dto.LocationResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant-scoped location management. */
public interface LocationService {

    List<LocationResponse> list();

    LocationResponse get(UUID id);

    LocationResponse create(LocationRequest request);

    LocationResponse update(UUID id, LocationRequest request);

    void delete(UUID id);
}
