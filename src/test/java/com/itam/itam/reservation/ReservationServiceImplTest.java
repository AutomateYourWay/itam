package com.itam.itam.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.CurrentTenantProvider;
import com.itam.itam.reservation.dto.ReservationFilter;
import com.itam.itam.reservation.dto.ReservationRequest;
import com.itam.itam.reservation.dto.ReservationResponse;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

class ReservationServiceImplTest {

  private final ReservationRepository reservationRepository = mock(ReservationRepository.class);
  private final AssetRepository assetRepository = mock(AssetRepository.class);
  private final UserRepository userRepository = mock(UserRepository.class);
  private final CurrentTenantProvider currentTenantProvider = mock(CurrentTenantProvider.class);
  private final ReservationServiceImpl reservationService =
      new ReservationServiceImpl(
          reservationRepository, assetRepository, userRepository, currentTenantProvider);

  @Test
  void reserveCreatesReservationAndMarksAvailableAssetReserved() {
    UUID tenantId = UUID.randomUUID();
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Asset asset = new Asset(tenantId, "Laptop", AssetStatus.AVAILABLE);
    when(currentTenantProvider.requireTenantId()).thenReturn(tenantId);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(userRepository.findScopedById(userId)).thenReturn(Optional.of(user(tenantId)));
    when(reservationRepository.save(any(Reservation.class)))
        .thenAnswer(call -> call.getArgument(0));

    ReservationResponse response = reservationService.reserve(assetId, request(userId));

    assertThat(response.userId()).isEqualTo(userId);
    assertThat(response.dateFrom()).isEqualTo(Instant.parse("2026-05-09T10:00:00Z"));
    assertThat(response.dateTo()).isEqualTo(Instant.parse("2026-05-10T10:00:00Z"));
    assertThat(asset.getStatus()).isEqualTo(AssetStatus.RESERVED);
  }

  @Test
  void reserveRejectsOverlappingReservation() {
    UUID tenantId = UUID.randomUUID();
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Asset asset = new Asset(tenantId, "Laptop", AssetStatus.AVAILABLE);
    ReservationRequest request = request(userId);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(userRepository.findScopedById(userId)).thenReturn(Optional.of(user(tenantId)));
    when(reservationRepository.existsOverlappingScopedReservation(
            assetId, request.dateFrom(), request.dateTo()))
        .thenReturn(true);

    assertThatThrownBy(() -> reservationService.reserve(assetId, request))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Asset already has a reservation");
  }

  @Test
  void reserveRejectsCheckoutOverlap() {
    UUID tenantId = UUID.randomUUID();
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Asset asset = new Asset(tenantId, "Laptop", AssetStatus.AVAILABLE);
    asset.checkout(
        UUID.randomUUID(),
        Instant.parse("2026-05-09T12:00:00Z"),
        Instant.parse("2026-05-09T13:00:00Z"));
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(userRepository.findScopedById(userId)).thenReturn(Optional.of(user(tenantId)));

    assertThatThrownBy(() -> reservationService.reserve(assetId, request(userId)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("Asset is checked out during the requested reservation window");
  }

  @Test
  void reserveRejectsInvalidWindow() {
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(userRepository.findScopedById(userId)).thenReturn(Optional.of(user(UUID.randomUUID())));

    assertThatThrownBy(
            () ->
                reservationService.reserve(
                    assetId,
                    new ReservationRequest(
                        userId,
                        UUID.randomUUID(),
                        Instant.parse("2026-05-10T10:00:00Z"),
                        Instant.parse("2026-05-09T10:00:00Z"),
                        null)))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("dateTo must be after dateFrom");
  }

  @Test
  void reserveRejectsMissingUser() {
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Asset asset = new Asset(UUID.randomUUID(), "Laptop", AssetStatus.AVAILABLE);
    when(assetRepository.findScopedById(assetId)).thenReturn(Optional.of(asset));
    when(userRepository.findScopedById(userId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> reservationService.reserve(assetId, request(userId)))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("User not found");
  }

  @Test
  void filterReturnsTenantScopedReservationsSortedByStartDate() {
    UUID tenantId = UUID.randomUUID();
    UUID assetId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    UUID locationId = UUID.randomUUID();
    Asset asset = new Asset(tenantId, "Laptop", AssetStatus.AVAILABLE);
    Reservation reservation =
        new Reservation(
            tenantId,
            asset,
            userId,
            locationId,
            Instant.parse("2026-05-09T10:00:00Z"),
            Instant.parse("2026-05-10T10:00:00Z"),
            null);
    ReservationFilter filter =
        new ReservationFilter(
            assetId,
            userId,
            locationId,
            Instant.parse("2026-05-09T00:00:00Z"),
            Instant.parse("2026-05-11T00:00:00Z"));
    Sort sort = Sort.by(Sort.Direction.ASC, "dateFrom");
    when(currentTenantProvider.requireTenantId()).thenReturn(tenantId);
    when(reservationRepository.findAll(anyReservationSpecification(), eq(sort)))
        .thenReturn(List.of(reservation));

    List<ReservationResponse> response = reservationService.filter(filter);

    assertThat(response).hasSize(1);
    assertThat(response.getFirst().userId()).isEqualTo(userId);
    verify(reservationRepository).findAll(anyReservationSpecification(), eq(sort));
  }

  @Test
  void filterRejectsInvalidDateRange() {
    ReservationFilter filter =
        new ReservationFilter(
            null,
            null,
            null,
            Instant.parse("2026-05-11T00:00:00Z"),
            Instant.parse("2026-05-09T00:00:00Z"));

    assertThatThrownBy(() -> reservationService.filter(filter))
        .isInstanceOf(BadRequestException.class)
        .hasMessageContaining("dateTo must be after dateFrom");
  }

  private ReservationRequest request(UUID userId) {
    return new ReservationRequest(
        userId,
        UUID.randomUUID(),
        Instant.parse("2026-05-09T10:00:00Z"),
        Instant.parse("2026-05-10T10:00:00Z"),
        "Needs setup before pickup");
  }

  private Specification<Reservation> anyReservationSpecification() {
    return any();
  }

  private User user(UUID tenantId) {
    return new User(
        tenantId,
        "Jane",
        "Doe",
        "jane@example.test",
        UserRole.EMPLOYEE,
        "password-hash",
        UserStatus.ACTIVE);
  }
}
