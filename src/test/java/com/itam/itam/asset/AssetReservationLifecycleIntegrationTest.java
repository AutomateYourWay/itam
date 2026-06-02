package com.itam.itam.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.itam.itam.asset.dto.AssetCheckinRequest;
import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.location.Location;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.reservation.Reservation;
import com.itam.itam.reservation.ReservationRepository;
import com.itam.itam.reservation.ReservationService;
import com.itam.itam.reservation.ReservationStatus;
import com.itam.itam.reservation.dto.AvailabilityResponse;
import com.itam.itam.reservation.dto.ReservationRequest;
import com.itam.itam.reservation.dto.ReservationResponse;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import com.itam.itam.tenant.TenantStatus;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AssetReservationLifecycleIntegrationTest {

    @Autowired
    private AssetService assetService;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LocationRepository locationRepository;

    private Tenant tenant;
    private User employee;
    private User secondEmployee;
    private User manager;

    @BeforeEach
    void setUp() {
        tenant = tenantRepository
                .saveAndFlush(new Tenant("Lifecycle", unique("life"), null, TenantStatus.ACTIVE));
        TenantContext.setTenant(tenant);
        employee = user("Jane", "Employee", UserRole.EMPLOYEE);
        secondEmployee = user("John", "Employee", UserRole.EMPLOYEE);
        manager = user("Mary", "Technician", UserRole.TECHNICIAN);
    }

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void checkoutAndGoodCheckinUseOnlyAssetFields() {
        UUID pickupLocation = location("Pickup");
        UUID returnLocation = location("Return");
        UUID assetId = createAsset("Checkout laptop", AssetStatus.AVAILABLE, pickupLocation);
        Instant dueAt = futureDays(3);

        var checkout = assetService.checkout(
                assetId,
                new AssetCheckoutRequest(employee.getId(), pickupLocation, dueAt, null, null, null)
        );

        assertThat(checkout.status()).isEqualTo(AssetStatus.CHECKED_OUT);
        assertThat(checkout.checkedOutToId()).isEqualTo(employee.getId());
        assertThat(checkout.locationId()).isEqualTo(pickupLocation);
        assertThat(checkout.checkoutFrom()).isNotNull();
        assertThat(checkout.checkoutUntil()).isEqualTo(dueAt);

        var checkin = assetService.checkin(
                assetId,
                new AssetCheckinRequest(
                        returnLocation,
                        CheckoutCondition.GOOD,
                        null,
                        employee.getId()
                )
        );

        assertThat(checkin.status()).isEqualTo(AssetStatus.AVAILABLE);
        assertThat(checkin.locationId()).isEqualTo(returnLocation);
        assertThat(checkin.checkedOutToId()).isNull();
        assertThat(checkin.checkoutFrom()).isNull();
        assertThat(checkin.checkoutUntil()).isNull();
    }

    @Test
    void checkoutRejectsUnavailableAssetSameDayReturnReservationConflictAndInvalidOnBehalfActor() {
        UUID locationId = location("Edge");
        UUID assetId = createAsset("Edge laptop", AssetStatus.AVAILABLE, locationId);
        Instant tomorrow = futureDays(1);

        assertThatThrownBy(
                () -> assetService.checkout(
                        assetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                Instant.now(),
                                null,
                                null,
                                null
                        )
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("after today's date");

        assertThatThrownBy(
                () -> assetService.checkout(
                        assetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                tomorrow,
                                secondEmployee.getId(),
                                null,
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class).hasMessageContaining("admin, or technician");

        UUID maintenanceAssetId = createAsset(
                "Broken laptop",
                AssetStatus.MAINTENANCE,
                location("Maintenance")
        );
        assertThatThrownBy(
                () -> assetService.checkout(
                        maintenanceAssetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                tomorrow,
                                null,
                                null,
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class).hasMessageContaining("Expected AVAILABLE");

        reservationService.reserve(
                assetId,
                new ReservationRequest(
                        employee.getId(),
                        locationId,
                        Instant.now().minus(1, ChronoUnit.HOURS),
                        futureDays(2),
                        null
                )
        );

        assertThatThrownBy(
                () -> assetService.checkout(
                        assetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                futureDays(3),
                                null,
                                null,
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class)
                .hasMessageContaining("reserved during the requested checkout window");
    }

    @Test
    void damagedCheckinRequiresNotesAndMovesAssetToMaintenance() {
        UUID checkoutLocation = location("Damaged checkout");
        UUID returnLocation = location("Damaged return");
        UUID assetId = createAsset(
                "Damaged return laptop",
                AssetStatus.AVAILABLE,
                checkoutLocation
        );
        UUID availableAssetId = createAsset(
                "Never checked out laptop",
                AssetStatus.AVAILABLE,
                location("Available")
        );

        assertThatThrownBy(() -> assetService.checkin(availableAssetId, null))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Expected CHECKED_OUT");

        assetService.checkout(
                assetId,
                new AssetCheckoutRequest(
                        employee.getId(),
                        checkoutLocation,
                        futureDays(2),
                        null,
                        null,
                        null
                )
        );

        assertThatThrownBy(
                () -> assetService.checkin(
                        assetId,
                        new AssetCheckinRequest(
                                returnLocation,
                                CheckoutCondition.DAMAGED,
                                null,
                                employee.getId()
                        )
                )
        ).isInstanceOf(BadRequestException.class).hasMessageContaining("notes are required");

        var response = assetService.checkin(
                assetId,
                new AssetCheckinRequest(
                        returnLocation,
                        CheckoutCondition.DAMAGED,
                        "Cracked display",
                        employee.getId()
                )
        );

        assertThat(response.status()).isEqualTo(AssetStatus.MAINTENANCE);
        assertThat(response.checkedOutToId()).isNull();
    }

    @Test
    void reservationsDoNotChangeAssetStateAndCancellationFreesTheWindow() {
        UUID locationId = location("Reservation");
        UUID assetId = createAsset("Reservable laptop", AssetStatus.AVAILABLE, locationId);
        Instant from = futureDays(5);
        Instant to = futureDays(7);

        ReservationResponse first = reservationService.reserve(
                assetId,
                new ReservationRequest(employee.getId(), locationId, from, to, "Onboarding")
        );

        assertThat(first.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(assetRepository.findById(assetId).orElseThrow().getStatus())
                .isEqualTo(AssetStatus.AVAILABLE);

        assertThatThrownBy(
                () -> reservationService.reserve(
                        assetId,
                        new ReservationRequest(
                                secondEmployee.getId(),
                                locationId,
                                from.plus(1, ChronoUnit.DAYS),
                                to.plus(1, ChronoUnit.DAYS),
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class).hasMessageContaining("already has a reservation");

        ReservationResponse cancelled = reservationService.cancel(assetId, first.id());
        assertThat(cancelled.status()).isEqualTo(ReservationStatus.CANCELLED);

        ReservationResponse replacement = reservationService.reserve(
                assetId,
                new ReservationRequest(
                        secondEmployee.getId(),
                        locationId,
                        from.plus(1, ChronoUnit.DAYS),
                        to.plus(1, ChronoUnit.DAYS),
                        null
                )
        );
        assertThat(replacement.status()).isEqualTo(ReservationStatus.RESERVED);
    }

    @Test
    void reservationFulfillmentHonorsStartEndWindowAndMarksReservationFulfilled() {
        UUID assetId = createAsset(
                "Reservation checkout laptop",
                AssetStatus.AVAILABLE,
                location("Fulfillment")
        );
        UUID locationId = location("Fulfillment pickup");
        ReservationResponse expiredReservation = reservationService.reserve(
                assetId,
                new ReservationRequest(
                        employee.getId(),
                        locationId,
                        Instant.now().minus(3, ChronoUnit.DAYS),
                        Instant.now().minus(1, ChronoUnit.DAYS),
                        null
                )
        );

        assertThatThrownBy(
                () -> assetService.checkout(
                        assetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                futureDays(2),
                                null,
                                expiredReservation.id(),
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class).hasMessageContaining("after its end date");

        Reservation expired = reservationRepository.findById(expiredReservation.id()).orElseThrow();
        expired.expire();
        reservationRepository.saveAndFlush(expired);

        ReservationResponse futureReservation = reservationService.reserve(
                assetId,
                new ReservationRequest(
                        employee.getId(),
                        locationId,
                        futureDays(2),
                        futureDays(4),
                        null
                )
        );

        assertThatThrownBy(
                () -> assetService.checkout(
                        assetId,
                        new AssetCheckoutRequest(
                                employee.getId(),
                                locationId,
                                futureDays(5),
                                null,
                                futureReservation.id(),
                                null
                        )
                )
        ).isInstanceOf(ConflictException.class).hasMessageContaining("before its start date");

        reservationService.cancel(assetId, futureReservation.id());
        ReservationResponse currentReservation = reservationService.reserve(
                assetId,
                new ReservationRequest(
                        employee.getId(),
                        locationId,
                        Instant.now().minus(1, ChronoUnit.HOURS),
                        futureDays(3),
                        null
                )
        );

        assetService.checkout(
                assetId,
                new AssetCheckoutRequest(
                        employee.getId(),
                        locationId,
                        futureDays(3),
                        manager.getId(),
                        currentReservation.id(),
                        null
                )
        );

        Reservation fulfilled = reservationRepository.findById(currentReservation.id())
                .orElseThrow();
        assertThat(fulfilled.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
        assertThat(assetRepository.findById(assetId).orElseThrow().getStatus())
                .isEqualTo(AssetStatus.CHECKED_OUT);
    }

    @Test
    void availabilityAccountsForReservedWindowsAndActiveCheckout() {
        UUID locationId = location("Availability");
        UUID assetId = createAsset("Availability laptop", AssetStatus.AVAILABLE, locationId);
        Instant from = futureDays(8);
        Instant to = futureDays(10);

        AvailabilityResponse open = reservationService.availability(assetId, from, to);
        assertThat(open.available()).isTrue();

        reservationService.reserve(
                assetId,
                new ReservationRequest(employee.getId(), locationId, from, to, null)
        );
        AvailabilityResponse reserved = reservationService
                .availability(assetId, from.plus(1, ChronoUnit.DAYS), to);
        assertThat(reserved.available()).isFalse();
        assertThat(reserved.conflictingReservations()).hasSize(1);

        UUID checkedOutAssetId = createAsset(
                "Checked out availability laptop",
                AssetStatus.AVAILABLE,
                location("Checkout")
        );
        UUID checkoutLocation = location("Availability checkout");
        assetService.checkout(
                checkedOutAssetId,
                new AssetCheckoutRequest(
                        employee.getId(),
                        checkoutLocation,
                        futureDays(3),
                        null,
                        null,
                        null
                )
        );

        AvailabilityResponse checkedOut = reservationService.availability(
                checkedOutAssetId,
                Instant.now().plus(1, ChronoUnit.HOURS),
                futureDays(2)
        );
        assertThat(checkedOut.available()).isFalse();
        assertThat(checkedOut.activeCheckoutConflict()).isTrue();
    }

    private UUID createAsset(String name, AssetStatus status, UUID locationId) {
        return assetService.create(
                new AssetRequest(
                        name,
                        unique("SEQ"),
                        locationId,
                        status,
                        unique("AIN"),
                        "Test asset",
                        "Acme",
                        unique("BIOS"),
                        BigDecimal.valueOf(1000),
                        BigDecimal.valueOf(100),
                        null,
                        null
                )
        ).id();
    }

    private User user(String firstName, String lastName, UserRole role) {
        return userRepository.saveAndFlush(
                new User(
                        firstName,
                        lastName,
                        unique(firstName).toLowerCase() + "@example.test",
                        role,
                        "password-hash",
                        UserStatus.ACTIVE
                )
        );
    }

    private UUID location(String name) {
        Location location = new Location(unique(name));
        location.update(unique(name), null, null, null, null, null);
        return locationRepository.saveAndFlush(location).getId();
    }

    private Instant futureDays(long days) {
        return Instant.now().plus(days, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    }

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
