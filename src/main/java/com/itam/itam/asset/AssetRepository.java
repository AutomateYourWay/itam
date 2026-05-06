package com.itam.itam.asset;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, UUID> {

  List<Asset> findAllByTenantIdOrderByNameAsc(UUID tenantId);

  Optional<Asset> findByIdAndTenantId(UUID id, UUID tenantId);

  boolean existsByTenantIdAndAinIgnoreCase(UUID tenantId, String ain);

  boolean existsByTenantIdAndAinIgnoreCaseAndIdNot(UUID tenantId, String ain, UUID id);
}
