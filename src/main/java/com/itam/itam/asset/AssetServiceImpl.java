package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.CurrentTenantProvider;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default asset service implementation with tenant-scoped repository access. */
@Service
@Transactional(readOnly = true)
public class AssetServiceImpl implements AssetService {

  private final AssetRepository assetRepository;
  private final CurrentTenantProvider currentTenantProvider;

  public AssetServiceImpl(
      AssetRepository assetRepository, CurrentTenantProvider currentTenantProvider) {
    this.assetRepository = assetRepository;
    this.currentTenantProvider = currentTenantProvider;
  }

  @Override
  /** Lists assets for the current tenant. */
  public List<AssetResponse> list() {
    return assetRepository.findAllScoped().stream().map(AssetResponse::from).toList();
  }

  @Override
  /** Returns an asset from the current tenant or fails when it does not exist. */
  public AssetResponse get(UUID id) {
    return AssetResponse.from(findAsset(id));
  }

  @Override
  @Transactional
  /** Creates an asset for the current tenant. */
  public AssetResponse create(AssetRequest request) {
    ensureAinAvailable(request.ain(), null);
    Asset asset =
        new Asset(currentTenantProvider.requireTenantId(), request.name(), request.status());
    apply(asset, request);
    return AssetResponse.from(assetRepository.save(asset));
  }

  @Override
  @Transactional
  /** Updates an asset after enforcing tenant-scoped AIN uniqueness. */
  public AssetResponse update(UUID id, AssetRequest request) {
    Asset asset = findAsset(id);
    ensureAinAvailable(request.ain(), id);
    apply(asset, request);
    return AssetResponse.from(asset);
  }

  @Override
  @Transactional
  /** Deletes an asset from the current tenant scope. */
  public void delete(UUID id) {
    assetRepository.delete(findAsset(id));
  }

  /** Loads a tenant-scoped asset or throws a consistent not-found exception. */
  private Asset findAsset(UUID id) {
    return assetRepository
        .findScopedById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
  }

  /** Enforces case-insensitive asset inventory number uniqueness within the current tenant. */
  private void ensureAinAvailable(String ain, UUID currentAssetId) {
    if (ain == null || ain.isBlank()) {
      return;
    }
    boolean taken =
        currentAssetId == null
            ? assetRepository.existsScopedByAinIgnoreCase(ain)
            : assetRepository.existsScopedByAinIgnoreCaseAndIdNot(ain, currentAssetId);
    if (taken) {
      throw new ConflictException("Asset AIN is already in use for this tenant");
    }
  }

  /** Copies request fields into the asset aggregate. */
  private void apply(Asset asset, AssetRequest request) {
    asset.update(
        request.name(),
        request.seqsNum(),
        request.locationId(),
        request.assignedToId(),
        request.reservationId(),
        request.status(),
        request.ain(),
        request.description(),
        request.manufacturer(),
        request.biosSerialNumber(),
        request.purchasePrice(),
        request.salvageValue(),
        request.purchasedOn(),
        request.vendorId());
  }
}
