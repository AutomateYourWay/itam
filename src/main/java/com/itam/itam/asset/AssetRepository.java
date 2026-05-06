package com.itam.itam.asset;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetRepository extends JpaRepository<Asset, UUID> {

  @Query(
      """
      select asset
      from Asset asset
      where asset.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      order by asset.name asc
      """)
  List<Asset> findAllScoped();

  @Query(
      """
      select asset
      from Asset asset
      where asset.id = :id
        and asset.tenantId = ?#{@currentTenantProvider.requireTenantId()}
      """)
  Optional<Asset> findScopedById(@Param("id") UUID id);

  @Query(
      """
      select count(asset) > 0
      from Asset asset
      where asset.tenantId = ?#{@currentTenantProvider.requireTenantId()}
        and lower(asset.ain) = lower(:ain)
      """)
  boolean existsScopedByAinIgnoreCase(@Param("ain") String ain);

  @Query(
      """
      select count(asset) > 0
      from Asset asset
      where asset.tenantId = ?#{@currentTenantProvider.requireTenantId()}
        and lower(asset.ain) = lower(:ain)
        and asset.id <> :id
      """)
  boolean existsScopedByAinIgnoreCaseAndIdNot(@Param("ain") String ain, @Param("id") UUID id);
}
