package com.itam.itam.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.tenant.CurrentTenantProvider;
import com.itam.itam.reservation.ReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AssetServiceImplTest {

  private final AssetRepository assetRepository = mock(AssetRepository.class);
  private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
  private final CurrentTenantProvider currentTenantProvider = mock(CurrentTenantProvider.class);
  private final Instant now = Instant.parse("2026-05-08T10:15:30Z");
  private final AssetServiceImpl assetService =
      new AssetServiceImpl(
          assetRepository,
          reservationRepository,
          currentTenantProvider,
          Clock.fixed(now, ZoneOffset.UTC));

  @Test
  void checkoutDefaultsMissingDatesAndMovesAssetToCheckedOut() {
    UUID assetId = UUID.randomUUID();
    UUID checkedOutToId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    AssetResponse response =
        assetService.checkout(assetId, new AssetCheckoutRequest(checkedOutToId, null, null));

    assertThat(response.status()).isEqualTo(AssetStatus.CHECKED_OUT);
    assertThat(response.checkedOutToId()).isEqualTo(checkedOutToId);
    assertThat(response.checkoutFrom()).isEqualTo(now);
    assertThat(response.checkoutUntil()).isEqualTo(now.plusSeconds(7 * 24 * 60 * 60));
  }

  @Test
  void checkoutAllowsReservedAssets() {
    UUID assetId = UUID.randomUUID();
    UUID checkedOutToId = UUID.randomUUID();
    Instant checkoutFrom = Instant.parse("2026-05-09T10:00:00Z");
    Instant checkoutUntil = Instant.parse("2026-05-10T10:00:00Z");
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.RESERVED);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    AssetResponse response =
        assetService.checkout(
            assetId, new AssetCheckoutRequest(checkedOutToId, checkoutFrom, checkoutUntil));

    assertThat(response.status()).isEqualTo(AssetStatus.CHECKED_OUT);
    assertThat(response.checkoutFrom()).isEqualTo(checkoutFrom);
    assertThat(response.checkoutUntil()).isEqualTo(checkoutUntil);
  }

  @Test
  void checkoutRejectsUnavailableTransition() {
    UUID assetId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.REPAIR);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    assertThatThrownBy(
            () ->
                assetService.checkout(
                    assetId, new AssetCheckoutRequest(UUID.randomUUID(), null, null)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Asset cannot be checked out");
  }

  @Test
  void checkoutRejectsUntilBeforeFrom() {
    UUID assetId = UUID.randomUUID();
    Instant checkoutFrom = Instant.parse("2026-05-10T10:00:00Z");
    Instant checkoutUntil = Instant.parse("2026-05-09T10:00:00Z");
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    assertThatThrownBy(
            () ->
                assetService.checkout(
                    assetId,
                    new AssetCheckoutRequest(UUID.randomUUID(), checkoutFrom, checkoutUntil)))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("checkoutUntil must be after checkoutFrom");
  }

  @Test
  void checkoutRejectsReservationOverlap() {
    UUID assetId = UUID.randomUUID();
    Instant checkoutFrom = Instant.parse("2026-05-09T10:00:00Z");
    Instant checkoutUntil = Instant.parse("2026-05-10T10:00:00Z");
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(reservationRepository.existsOverlappingScopedReservation(
            assetId, checkoutFrom, checkoutUntil))
        .thenReturn(true);

    assertThatThrownBy(
            () ->
                assetService.checkout(
                    assetId,
                    new AssetCheckoutRequest(UUID.randomUUID(), checkoutFrom, checkoutUntil)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Asset is reserved during the requested checkout window");
  }

  @Test
  void checkinClearsCheckoutDetailsAndMovesAssetToAvailable() {
    UUID assetId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    asset.checkout(UUID.randomUUID(), now, now.plusSeconds(60));
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    AssetResponse response = assetService.checkin(assetId);

    assertThat(response.status()).isEqualTo(AssetStatus.AVAILABLE);
    assertThat(response.checkedOutToId()).isNull();
    assertThat(response.checkoutFrom()).isNull();
    assertThat(response.checkoutUntil()).isNull();
  }

  @Test
  void checkinRejectsAssetsThatAreNotCheckedOut() {
    UUID assetId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    assertThatThrownBy(() -> assetService.checkin(assetId))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Asset cannot be checked in");
  }

  @Test
  void createRejectsCheckedOutStatus() {
    assertThatThrownBy(() -> assetService.create(assetRequest(AssetStatus.CHECKED_OUT)))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("Use the checkout endpoint");
  }

  @Test
  void updateRejectsChangingIntoCheckedOutStatus() {
    UUID assetId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    assertThatThrownBy(() -> assetService.update(assetId, assetRequest(AssetStatus.CHECKED_OUT)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Use a lifecycle endpoint");
  }

  @Test
  void updateRejectsChangingOutOfCheckedOutStatus() {
    UUID assetId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    asset.checkout(UUID.randomUUID(), now, now.plusSeconds(60));
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));

    assertThatThrownBy(() -> assetService.update(assetId, assetRequest(AssetStatus.AVAILABLE)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Use a lifecycle endpoint");
  }

  private AssetRequest assetRequest(AssetStatus status) {
    return new AssetRequest(
        "Laptop", null, null, status, null, null, null, null, null, null, null, null);
  }
}
