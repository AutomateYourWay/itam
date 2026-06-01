package com.itam.itam.agent;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoftwareInstallationRepository extends JpaRepository<SoftwareInstallation, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);

    List<SoftwareInstallation> findAllByTenantIdAndDeviceIdOrderByNameAsc(
            UUID tenantId,
            UUID deviceId
    );
}
