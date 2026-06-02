package com.itam.itam.reservation;

import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.AssetStatus;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.reservation.dto.AvailabilityResponse;
import com.itam.itam.reservation.dto.ReservationFilter;
import com.itam.itam.reservation.dto.ReservationRequest;
import com.itam.itam.reservation.dto.ReservationResponse;
import com.itam.itam.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default reservation service implementation with tenant-scoped repository
 * access.
 */
@Service
@Transactional(readOnly = true)
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public ReservationServiceImpl(
            final ReservationRepository reservationRepository,
            final AssetRepository assetRepository,
            final UserRepository userRepository,
            final LocationRepository locationRepository,
            final AuditLogService auditLogService,
            final Clock clock
    ) {
        this.reservationRepository = reservationRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Override
    public List<ReservationResponse> listForAsset(UUID assetId) {
        ensureAssetExists(assetId);
        return reservationRepository.findAllByAssetIdOrderByDateFromAsc(assetId).stream()
                .map(ReservationResponse::from).toList();
    }

    @Override
    public List<ReservationResponse> filter(ReservationFilter filter) {
        ensureValidFilterWindow(filter.dateFrom(), filter.dateTo());
        return reservationRepository
                .findAll(toSpecification(filter), Sort.by(Sort.Direction.ASC, "dateFrom")).stream()
                .map(ReservationResponse::from).toList();
    }

    @Override
    public ReservationResponse get(UUID assetId, UUID reservationId) {
        ensureAssetExists(assetId);
        return ReservationResponse.from(findReservation(assetId, reservationId));
    }

    @Override
    @Transactional
    public ReservationResponse reserve(UUID assetId, ReservationRequest request) {
        Asset asset = ensureAssetExists(assetId);
        ensureUserExists(request.userId());
        ensureLocationExists(request.locationId());
        ensureValidWindow(request.dateFrom(), request.dateTo());
        asset.ensureCanReserve();
        ensureNoActiveCheckoutOverlap(assetId, request.dateFrom(), request.dateTo());
        ensureReservationWindowAvailable(assetId, request.dateFrom(), request.dateTo());

        Reservation reservation = new Reservation(
                asset,
                request.userId(),
                request.locationId(),
                request.dateFrom(),
                request.dateTo(),
                request.comments()
        );
        final ReservationResponse response = ReservationResponse
                .from(reservationRepository.save(reservation));
        auditLogService.log(
                AuditAction.RESERVE,
                AuditResourceType.ASSET,
                assetId,
                asset.getName(),
                null,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public ReservationResponse cancel(UUID assetId, UUID reservationId) {
        ensureAssetExists(assetId);
        Reservation reservation = findReservation(assetId, reservationId);
        final ReservationResponse oldValues = ReservationResponse.from(reservation);
        if (!reservation.isReserved()) {
            throw new ConflictException("Only RESERVED reservations can be cancelled");
        }
        if (Instant.now(clock).isAfter(reservation.getDateTo())) {
            throw new ConflictException("Expired reservations cannot be cancelled");
        }
        reservation.cancel();
        final ReservationResponse response = ReservationResponse.from(reservation);
        auditLogService.log(
                AuditAction.CANCEL_RESERVATION,
                AuditResourceType.ASSET,
                assetId,
                reservation.getAsset().getName(),
                oldValues,
                response
        );
        return response;
    }

    @Override
    public AvailabilityResponse availability(UUID assetId, Instant dateFrom, Instant dateTo) {
        Asset asset = ensureAssetExists(assetId);
        ensureValidWindow(dateFrom, dateTo);
        boolean lifecycleAvailable = asset.getStatus() == AssetStatus.AVAILABLE;
        boolean activeCheckoutConflict = activeCheckoutOverlaps(asset, dateFrom, dateTo);
        List<ReservationResponse> conflictingReservations = reservationRepository
                .findAllByAssetIdAndStatusAndDateFromBeforeAndDateToAfter(
                        assetId,
                        ReservationStatus.RESERVED,
                        dateTo,
                        dateFrom
                ).stream().map(ReservationResponse::from).toList();
        return new AvailabilityResponse(
                assetId,
                dateFrom,
                dateTo,
                lifecycleAvailable && !activeCheckoutConflict && conflictingReservations.isEmpty(),
                activeCheckoutConflict,
                conflictingReservations
        );
    }

    private Asset ensureAssetExists(UUID assetId) {
        return assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + assetId));
    }

    private void ensureUserExists(UUID userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private void ensureLocationExists(UUID locationId) {
        if (!locationRepository.existsById(locationId)) {
            throw new ResourceNotFoundException("Location not found: " + locationId);
        }
    }

    private Reservation findReservation(UUID assetId, UUID reservationId) {
        return reservationRepository.findByAssetIdAndId(assetId, reservationId).orElseThrow(
                () -> new ResourceNotFoundException("Reservation not found: " + reservationId)
        );
    }

    private Specification<Reservation> toSpecification(ReservationFilter filter) {
        Specification<Reservation> specification = Specification.unrestricted();
        if (filter.assetId() != null) {
            specification = specification
                    .and(ReservationSpecifications.hasAssetId(filter.assetId()));
        }
        if (filter.userId() != null) {
            specification = specification.and(ReservationSpecifications.hasUserId(filter.userId()));
        }
        if (filter.locationId() != null) {
            specification = specification
                    .and(ReservationSpecifications.hasLocationId(filter.locationId()));
        }
        if (filter.dateFrom() != null && filter.dateTo() != null) {
            return specification.and(
                    ReservationSpecifications.overlapsWindow(filter.dateFrom(), filter.dateTo())
            );
        }
        if (filter.dateFrom() != null) {
            specification = specification
                    .and(ReservationSpecifications.endsAfterOrAt(filter.dateFrom()));
        }
        if (filter.dateTo() != null) {
            specification = specification
                    .and(ReservationSpecifications.startsBeforeOrAt(filter.dateTo()));
        }
        return specification;
    }

    private void ensureValidWindow(Instant dateFrom, Instant dateTo) {
        if (!dateTo.isAfter(dateFrom)) {
            throw new BadRequestException("dateTo must be after dateFrom");
        }
    }

    private void ensureValidFilterWindow(Instant dateFrom, Instant dateTo) {
        if (dateFrom != null && dateTo != null && !dateTo.isAfter(dateFrom)) {
            throw new BadRequestException("dateTo must be after dateFrom");
        }
    }

    private void ensureReservationWindowAvailable(UUID assetId, Instant dateFrom, Instant dateTo) {
        if (reservationRepository.existsByAssetIdAndStatusAndDateFromBeforeAndDateToAfter(
                assetId,
                ReservationStatus.RESERVED,
                dateTo,
                dateFrom
        )) {
            throw new ConflictException("Asset already has a reservation in this time window");
        }
    }

    private void ensureNoActiveCheckoutOverlap(UUID assetId, Instant dateFrom, Instant dateTo) {
        Asset asset = ensureAssetExists(assetId);
        if (activeCheckoutOverlaps(asset, dateFrom, dateTo)) {
            throw new ConflictException(
                    "Asset is checked out during the requested reservation window"
            );
        }
    }

    private boolean activeCheckoutOverlaps(Asset asset, Instant dateFrom, Instant dateTo) {
        return asset.getStatus() == AssetStatus.CHECKED_OUT && asset.getCheckoutFrom() != null
                && asset.getCheckoutUntil() != null && asset.getCheckoutFrom().isBefore(dateTo)
                && asset.getCheckoutUntil().isAfter(dateFrom);
    }
}
