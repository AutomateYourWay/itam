package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetCheckinRequest;
import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.notification.NotificationService;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.reservation.Reservation;
import com.itam.itam.reservation.ReservationRepository;
import com.itam.itam.reservation.ReservationStatus;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default asset service implementation with tenant-scoped repository access.
 */
@Service
@Transactional(readOnly = true)
public class AssetServiceImpl implements AssetService {

    private final AssetRepository assetRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    @Autowired
    public AssetServiceImpl(
            AssetRepository assetRepository,
            ReservationRepository reservationRepository,
            UserRepository userRepository,
            LocationRepository locationRepository,
            NotificationService notificationService
    ) {
        this(
                assetRepository,
                reservationRepository,
                userRepository,
                locationRepository,
                notificationService,
                Clock.systemUTC()
        );
    }

    AssetServiceImpl(
            AssetRepository assetRepository,
            ReservationRepository reservationRepository,
            UserRepository userRepository,
            LocationRepository locationRepository,
            NotificationService notificationService,
            Clock clock
    ) {
        this.assetRepository = assetRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    /** Lists assets for the current tenant. */
    @Override
    public List<AssetResponse> list() {
        return assetRepository.findAllByOrderByNameAsc().stream().map(AssetResponse::from).toList();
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
        ensureLocationExists(request.locationId());
        Asset asset = new Asset(request.name(), request.status());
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
        ensureLocationExists(request.locationId());
        apply(asset, request);
        return AssetResponse.from(asset);
    }

    /** Deletes an asset from the current tenant scope. */
    @Override
    @Transactional
    public void delete(UUID id) {
        assetRepository.delete(findAsset(id));
    }

    /** Checks out an available asset from today until the requested return date. */
    @Override
    @Transactional
    public AssetResponse checkout(UUID id, AssetCheckoutRequest request) {
        Asset asset = findAsset(id);
        Instant now = Instant.now(clock);
        ensureUserExists(request.checkedOutToId());
        ensureLocationExists(request.locationId());
        UUID performedById = request.performedById() == null
                ? request.checkedOutToId()
                : request.performedById();
        User performer = ensureUserExists(performedById);
        ensureCanPerformCheckout(request.checkedOutToId(), performedById, performer);
        if (!returnDateIsAfterToday(request.checkoutUntil(), now)) {
            throw new BadRequestException("checkoutUntil must be after today's date");
        }
        Reservation reservation = resolveReservation(id, request.reservationId(), now);
        ensureNoReservationOverlapsCheckout(id, now, request.checkoutUntil(), reservation);
        asset.checkout(
                request.checkedOutToId(),
                request.locationId(),
                now,
                request.checkoutUntil()
        );
        if (reservation != null) {
            reservation.fulfill();
        }
        return AssetResponse.from(asset);
    }

    private boolean returnDateIsAfterToday(Instant checkoutUntil, Instant now) {
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        LocalDate returnDate = LocalDate.ofInstant(checkoutUntil, ZoneOffset.UTC);
        return returnDate.isAfter(today);
    }

    /** Checks in a checked-out asset and records return condition/location. */
    @Override
    @Transactional
    public AssetResponse checkin(UUID id, AssetCheckinRequest request) {
        Asset asset = findAsset(id);
        if (asset.getStatus() != AssetStatus.CHECKED_OUT) {
            throw new ConflictException(
                    "Asset cannot be checked in from status " + asset.getStatus()
                            + ". Expected CHECKED_OUT"
            );
        }
        AssetCheckinRequest safeRequest = request == null
                ? new AssetCheckinRequest(null, null, null, null)
                : request;
        CheckoutCondition condition = safeRequest.condition() == null
                ? CheckoutCondition.GOOD
                : safeRequest.condition();
        if (condition == CheckoutCondition.DAMAGED
                && (safeRequest.notes() == null || safeRequest.notes().isBlank())) {
            throw new BadRequestException("notes are required when condition is DAMAGED");
        }
        UUID returnLocationId = safeRequest.returnLocationId() == null
                ? asset.getLocationId()
                : safeRequest.returnLocationId();
        ensureLocationExists(returnLocationId);
        asset.checkin(returnLocationId, condition);
        if (condition == CheckoutCondition.DAMAGED) {
            notificationService.assetReturnedDamaged(asset);
        }
        return AssetResponse.from(asset);
    }

    /** Loads a tenant-scoped asset or throws a consistent not-found exception. */
    private Asset findAsset(UUID id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
    }

    /**
     * Enforces case-insensitive asset inventory number uniqueness within the
     * current tenant.
     */
    private void ensureAinAvailable(String ain, UUID currentAssetId) {
        if (ain == null || ain.isBlank()) {
            return;
        }
        boolean taken = currentAssetId == null
                ? assetRepository.existsByAinIgnoreCase(ain)
                : assetRepository.existsByAinIgnoreCaseAndIdNot(ain, currentAssetId);
        if (taken) {
            throw new ConflictException("Asset AIN is already in use for this tenant");
        }
    }

    private User ensureUserExists(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private void ensureLocationExists(UUID locationId) {
        if (locationId != null && !locationRepository.existsById(locationId)) {
            throw new ResourceNotFoundException("Location not found: " + locationId);
        }
    }

    private void ensureCanPerformCheckout(UUID checkedOutToId, UUID performedById, User performer) {
        if (checkedOutToId.equals(performedById)) {
            return;
        }
        if (performer.getRole() != UserRole.ADMIN && performer.getRole() != UserRole.MANAGER) {
            throw new ConflictException(
                    "Only an admin or manager can check out on behalf of another user"
            );
        }
    }

    private Reservation resolveReservation(UUID assetId, UUID reservationId, Instant now) {
        if (reservationId == null) {
            return null;
        }
        Reservation reservation = reservationRepository.findByAssetIdAndId(
                assetId,
                reservationId
        ).orElseThrow(
                () -> new ResourceNotFoundException("Reservation not found: " + reservationId)
        );
        if (!reservation.isReserved()) {
            throw new ConflictException("Only RESERVED reservations can be fulfilled");
        }
        if (now.isBefore(reservation.getDateFrom())) {
            throw new ConflictException("Reservation cannot be fulfilled before its start date");
        }
        if (!now.isBefore(reservation.getDateTo())) {
            throw new ConflictException(
                    "Reservation cannot be fulfilled after its end date has passed"
            );
        }
        return reservation;
    }

    /** Prevents checking out an asset during another reserved time window. */
    private void ensureNoReservationOverlapsCheckout(
            UUID assetId,
            Instant checkoutFrom,
            Instant checkoutUntil,
            Reservation reservationToFulfill
    ) {
        List<Reservation> conflicts = reservationRepository
                .findAllByAssetIdAndStatusAndDateFromBeforeAndDateToAfter(
                        assetId,
                        ReservationStatus.RESERVED,
                        checkoutUntil,
                        checkoutFrom
                );
        boolean hasBlockingConflict = conflicts.stream().anyMatch(
                reservation -> reservationToFulfill == null
                        || !reservation.getId().equals(reservationToFulfill.getId())
        );
        if (hasBlockingConflict) {
            throw new ConflictException("Asset is reserved during the requested checkout window");
        }
    }

    /** Prevents bypassing checkout lifecycle rules through create requests. */
    private void ensureCreateStatusAllowed(AssetStatus requestedStatus) {
        if (requestedStatus == AssetStatus.CHECKED_OUT) {
            throw new BadRequestException(
                    "Use the checkout endpoint to set an asset to CHECKED_OUT"
            );
        }
    }

    /**
     * Prevents bypassing checkout lifecycle rules through general asset updates.
     */
    private void ensureGenericStatusUpdateAllowed(Asset asset, AssetStatus requestedStatus) {
        boolean touchesCheckedOutState = asset.getStatus() == AssetStatus.CHECKED_OUT
                || requestedStatus == AssetStatus.CHECKED_OUT;
        boolean changesStatus = asset.getStatus() != requestedStatus;
        if (touchesCheckedOutState && changesStatus) {
            throw new ConflictException(
                    "Use a lifecycle endpoint to change CHECKED_OUT asset status"
            );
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
                request.vendorId()
        );
    }
}
