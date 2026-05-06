package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssetService {

  private final AssetRepository assetRepository;

  public AssetService(AssetRepository assetRepository) {
    this.assetRepository = assetRepository;
  }

  public List<AssetResponse> list() {
    UUID tenantId = TenantContext.requireTenantId();
    return assetRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
        .map(AssetResponse::from)
        .toList();
  }

  public AssetResponse get(UUID id) {
    return AssetResponse.from(findAsset(id, TenantContext.requireTenantId()));
  }

  @Transactional
  public AssetResponse create(AssetRequest request) {
    UUID tenantId = TenantContext.requireTenantId();
    ensureAinAvailable(tenantId, request.ain(), null);
    Asset asset = new Asset(tenantId, request.name(), request.status());
    apply(asset, request);
    return AssetResponse.from(assetRepository.save(asset));
  }

  @Transactional
  public AssetResponse update(UUID id, AssetRequest request) {
    UUID tenantId = TenantContext.requireTenantId();
    Asset asset = findAsset(id, tenantId);
    ensureAinAvailable(tenantId, request.ain(), id);
    apply(asset, request);
    return AssetResponse.from(asset);
  }

  @Transactional
  public void delete(UUID id) {
    assetRepository.delete(findAsset(id, TenantContext.requireTenantId()));
  }

  private Asset findAsset(UUID id, UUID tenantId) {
    return assetRepository
        .findByIdAndTenantId(id, tenantId)
        .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
  }

  private void ensureAinAvailable(UUID tenantId, String ain, UUID currentAssetId) {
    if (ain == null || ain.isBlank()) {
      return;
    }
    boolean taken =
        currentAssetId == null
            ? assetRepository.existsByTenantIdAndAinIgnoreCase(tenantId, ain)
            : assetRepository.existsByTenantIdAndAinIgnoreCaseAndIdNot(
                tenantId, ain, currentAssetId);
    if (taken) {
      throw new ConflictException("Asset AIN is already in use for this tenant");
    }
  }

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
