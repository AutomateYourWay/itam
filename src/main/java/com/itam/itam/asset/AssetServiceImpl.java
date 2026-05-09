package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.CurrentTenantProvider;
import com.itam.itam.reservation.ReservationRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default asset service implementation with tenant-scoped repository access. */
@Service
@Transactional(readOnly = true)
public class AssetServiceImpl implements AssetService {

  private final AssetRepository assetRepository;
  private final ReservationRepository reservationRepository;
  private final CurrentTenantProvider currentTenantProvider;
  private final Clock clock;

  @Autowired
  public AssetServiceImpl(
      AssetRepository assetRepository,
      ReservationRepository reservationRepository,
      CurrentTenantProvider currentTenantProvider) {
    this(assetRepository, reservationRepository, currentTenantProvider, Clock.systemUTC());
  }

  AssetServiceImpl(
      AssetRepository assetRepository,
      ReservationRepository reservationRepository,
      CurrentTenantProvider currentTenantProvider,
      Clock clock) {
    this.assetRepository = assetRepository;
    this.reservationRepository = reservationRepository;
    this.currentTenantProvider = currentTenantProvider;
    this.clock = clock;
  }

  /** Lists assets for the current tenant. */
  @Override
  public List<AssetResponse> list() {
    return assetRepository.findAllScoped().stream().map(AssetResponse::from).toList();
  }

  /** Returns an asset from the current tenant or fails when it does not exist. */
  @Override
  public AssetResponse get(UUID id) {
    return AssetResponse.from(findAsset(id));
  }

  /** Creates an asset for the current tenant. */
  @Override
  @Transactional
  public AssetResponse create(AssetRequest request) {
    ensureCreateStatusAllowed(request.status());
    ensureAinAvailable(request.ain(), null);
    Asset asset =
        new Asset(currentTenantProvider.requireTenantId(), request.name(), request.status());
    apply(asset, request);
    return AssetResponse.from(assetRepository.save(asset));
  }

  /** Updates an asset after enforcing tenant-scoped AIN uniqueness. */
  @Override
  @Transactional
  public AssetResponse update(UUID id, AssetRequest request) {
    Asset asset = findAsset(id);
    ensureAinAvailable(request.ain(), id);
    ensureGenericStatusUpdateAllowed(asset, request.status());
    apply(asset, request);
    return AssetResponse.from(asset);
  }

  /** Deletes an asset from the current tenant scope. */
  @Override
  @Transactional
  public void delete(UUID id) {
    assetRepository.delete(findAsset(id));
  }

  /** Checks out an asset using defaults for missing checkout dates. */
  @Override
  @Transactional
  public AssetResponse checkout(UUID id, AssetCheckoutRequest request) {
    Asset asset = findAsset(id);
    Instant now = Instant.now(clock);
    Instant checkoutFrom = request.checkoutFrom() == null ? now : request.checkoutFrom();
    Instant checkoutUntil =
        request.checkoutUntil() == null ? now.plus(Duration.ofDays(7)) : request.checkoutUntil();
    if (!checkoutUntil.isAfter(checkoutFrom)) {
      throw new BadRequestException("checkoutUntil must be after checkoutFrom");
    }
    ensureNoReservationOverlapsCheckout(id, checkoutFrom, checkoutUntil);
    asset.checkout(request.checkedOutToId(), checkoutFrom, checkoutUntil);
    return AssetResponse.from(asset);
  }

  /** Checks in a checked-out asset and clears checkout metadata. */
  @Override
  @Transactional
  public AssetResponse checkin(UUID id) {
    Asset asset = findAsset(id);
    asset.checkin();
    return AssetResponse.from(asset);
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

  /** Prevents checking out an asset during a reserved time window. */
  private void ensureNoReservationOverlapsCheckout(
      UUID assetId, Instant checkoutFrom, Instant checkoutUntil) {
    if (reservationRepository.existsOverlappingScopedReservation(
        assetId, checkoutFrom, checkoutUntil)) {
      throw new ConflictException("Asset is reserved during the requested checkout window");
    }
  }

  /** Prevents bypassing checkout lifecycle rules through create requests. */
  private void ensureCreateStatusAllowed(AssetStatus requestedStatus) {
    if (requestedStatus == AssetStatus.CHECKED_OUT) {
      throw new BadRequestException("Use the checkout endpoint to set an asset to CHECKED_OUT");
    }
  }

  /** Prevents bypassing checkout lifecycle rules through general asset updates. */
  private void ensureGenericStatusUpdateAllowed(Asset asset, AssetStatus requestedStatus) {
    boolean touchesCheckedOutState =
        asset.getStatus() == AssetStatus.CHECKED_OUT || requestedStatus == AssetStatus.CHECKED_OUT;
    boolean changesStatus = asset.getStatus() != requestedStatus;
    if (touchesCheckedOutState && changesStatus) {
      throw new ConflictException("Use a lifecycle endpoint to change CHECKED_OUT asset status");
    }
  }

  /** Copies request fields into the asset aggregate. */
  private void apply(Asset asset, AssetRequest request) {
    asset.update(
        request.name(),
        request.seqsNum(),
        request.locationId(),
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
