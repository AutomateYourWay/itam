package com.itam.itam.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant/company profile records. */
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    /** Checks whether a subdomain is already used by any tenant. */
    boolean existsBySubdomainIgnoreCase(String subdomain);

    /** Checks whether a subdomain is already used by another tenant. */
    boolean existsBySubdomainIgnoreCaseAndIdNot(String subdomain, UUID id);

    /** Finds a tenant by subdomain, ignoring case. */
    Optional<Tenant> findBySubdomainIgnoreCase(String subdomain);
}
