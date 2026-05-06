package com.itam.itam.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

  boolean existsBySubdomainIgnoreCase(String subdomain);

  boolean existsBySubdomainIgnoreCaseAndIdNot(String subdomain, UUID id);

  Optional<Tenant> findBySubdomainIgnoreCase(String subdomain);
}
