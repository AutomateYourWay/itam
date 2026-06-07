package com.itam.itam.agent;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoftwareInstallationRepository extends JpaRepository<SoftwareInstallation, UUID> {

    void deleteByTenantIdAndDeviceId(UUID tenantId, UUID deviceId);

    List<SoftwareInstallation> findAllByTenantIdAndDeviceIdOrderByNameAsc(
            UUID tenantId,
            UUID deviceId
    );

    List<SoftwareInstallation> findAllByTenantIdAndLastUsedAtBefore(
            UUID tenantId,
            java.time.Instant lastUsedBefore
    );

    @Query("""
            select lower(trim(s.name)) as normalizedName,
                   count(s.id) as installCount
            from SoftwareInstallation s
            where s.tenantId = :tenantId
              and s.name is not null
              and s.name <> ''
              and s.lastUsedAt is not null
              and s.lastUsedAt < :lastUsedBefore
            group by lower(trim(s.name))
            """)
    List<StaleSoftwareSummary> summarizeStaleByTenantId(
            @Param("tenantId") final UUID tenantId,
            @Param("lastUsedBefore") final java.time.Instant lastUsedBefore
    );

    @Query("""
            select lower(trim(s.name)) as normalizedName,
                   min(s.name) as name,
                   count(s.id) as installCount,
                   count(distinct s.deviceId) as deviceCount,
                   max(s.updatedAt) as lastDiscoveredAt,
                   max(s.lastUsedAt) as lastUsedAt
            from SoftwareInstallation s
            where s.tenantId = :tenantId
              and s.name is not null
              and s.name <> ''
            group by lower(trim(s.name))
            order by min(s.name)
            """)
    List<SoftwareInstallationSummary> summarizeByTenantId(@Param("tenantId") final UUID tenantId);

    interface SoftwareInstallationSummary {

        String getNormalizedName();

        String getName();

        Long getInstallCount();

        Long getDeviceCount();

        java.time.Instant getLastDiscoveredAt();

        java.time.Instant getLastUsedAt();
    }

    interface StaleSoftwareSummary {

        String getNormalizedName();

        Long getInstallCount();
    }
}
