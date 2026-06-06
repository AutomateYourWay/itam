package com.itam.itam.asset;

import com.itam.itam.agent.AgentDevice;
import com.itam.itam.agent.AgentDeviceRepository;
import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.asset.dto.AssetCheckinRequest;
import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetBulkRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.notification.NotificationService;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.location.LocationRepository;
import com.itam.itam.reservation.Reservation;
import com.itam.itam.reservation.ReservationRepository;
import com.itam.itam.reservation.ReservationStatus;
import com.itam.itam.tag.Tag;
import com.itam.itam.tag.TagRepository;
import com.itam.itam.user.User;
import com.itam.itam.user.UserPermission;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.vendor.VendorRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default asset service implementation with tenant-scoped repository access.
 */
@Service
@Transactional(readOnly = true)
public class AssetServiceImpl implements AssetService {

    private final AssetRepository assetRepository;
    private final AgentDeviceRepository agentDeviceRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final VendorRepository vendorRepository;
    private final TagRepository tagRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public AssetServiceImpl(
            final AssetRepository assetRepository,
            final AgentDeviceRepository agentDeviceRepository,
            final ReservationRepository reservationRepository,
            final UserRepository userRepository,
            final LocationRepository locationRepository,
            final VendorRepository vendorRepository,
            final TagRepository tagRepository,
            final NotificationService notificationService,
            final AuditLogService auditLogService,
            final Clock clock
    ) {
        this.assetRepository = assetRepository;
        this.agentDeviceRepository = agentDeviceRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.vendorRepository = vendorRepository;
        this.tagRepository = tagRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    /** Lists assets for the current tenant. */
    @Override
    public List<AssetResponse> list(final AuthenticatedUser authenticatedUser) {
        final List<Asset> assets = authenticatedUser.role() == UserRole.EMPLOYEE
                ? assetRepository.findAllByCheckedOutToIdOrderByNameAsc(authenticatedUser.userId())
                : assetRepository.findAllByOrderByNameAsc();
        final Map<UUID, AgentDevice> devicesByAssetId = devicesByAssetId(assets);
        return assets.stream().map(asset -> responseFrom(asset, devicesByAssetId)).toList();
    }

    /** Returns an asset from the current tenant or fails when it does not exist. */
    @Override
    public AssetResponse get(final UUID id, final AuthenticatedUser authenticatedUser) {
        final Asset asset = findAsset(id);
        ensureCanViewAsset(asset, authenticatedUser);
        return responseFrom(asset);
    }

    /** Creates an asset for the current tenant. */
    @Override
    @Transactional
    public AssetResponse create(AssetRequest request) {
        ensureCreateStatusAllowed(request.status());
        ensureAinAvailable(request.ain(), null);
        ensureLocationExists(request.locationId());
        ensureVendorExists(request.vendorId());
        final Set<Tag> tags = resolveTags(request.tagIds());
        Asset asset = new Asset(request.name(), request.status());
        apply(asset, request);
        asset.replaceTags(tags);
        final AssetResponse response = responseFrom(assetRepository.save(asset));
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                null,
                response
        );
        return response;
    }

    /** Updates an asset after enforcing tenant-scoped AIN uniqueness. */
    @Override
    @Transactional
    public AssetResponse update(UUID id, AssetRequest request) {
        Asset asset = findAsset(id);
        final AssetResponse oldValues = responseFrom(asset);
        ensureAinAvailable(request.ain(), id);
        ensureGenericStatusUpdateAllowed(asset, request.status());
        ensureLocationExists(request.locationId());
        ensureVendorExists(request.vendorId());
        final Set<Tag> tags = resolveTags(request.tagIds());
        apply(asset, request);
        asset.replaceTags(tags);
        final AssetResponse response = responseFrom(asset);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    /** Deletes an asset from the current tenant scope. */
    @Override
    @Transactional
    public void delete(UUID id) {
        final Asset asset = findAsset(id);
        final AssetResponse oldValues = responseFrom(asset);
        assetRepository.delete(asset);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.ASSET,
                oldValues.id(),
                oldValues.name(),
                oldValues,
                null
        );
    }

    @Override
    @Transactional
    public List<AssetResponse> bulk(
            final AssetBulkRequest request,
            final AuthenticatedUser authenticatedUser
    ) {
        if (request.assetIds() == null || request.assetIds().isEmpty()) {
            throw new BadRequestException("assetIds are required");
        }
        if (request.assetIds().size() > 1000) {
            throw new BadRequestException("Bulk operations support at most 1000 assets");
        }
        ensureBulkPermission(request, authenticatedUser);
        return request.assetIds().stream().map(assetId -> applyBulk(assetId, request)).toList();
    }

    private AssetResponse applyBulk(UUID assetId, AssetBulkRequest request) {
        Asset asset = findAsset(assetId);
        AssetResponse oldValues = responseFrom(asset);
        switch (request.operation()) {
            case "UPDATE_STATUS" ->
                asset.updateStatus(AssetStatus.valueOf(stringPayload(request, "status")));
            case "UPDATE_LOCATION" -> {
                UUID locationId = uuidPayload(request, "locationId");
                ensureLocationExists(locationId);
                asset.updateLocation(locationId);
            }
            case "UPDATE_VENDOR" -> {
                UUID vendorId = uuidPayload(request, "vendorId");
                ensureVendorExists(vendorId);
                asset.updateVendor(vendorId);
            }
            case "ADD_TAGS" -> asset.addTags(resolveTags(uuidListPayload(request, "tagIds")));
            case "REMOVE_TAGS" -> asset.removeTags(resolveTags(uuidListPayload(request, "tagIds")));
            case "ASSIGN_USER" ->
                asset.assignTo(ensureUserExists(uuidPayload(request, "userId")).getId());
            case "DELETE" -> asset.updateStatus(AssetStatus.RETIRED);
            default ->
                throw new BadRequestException("Unsupported bulk operation: " + request.operation());
        }
        AssetResponse response = responseFrom(asset);
        auditLogService.log(
                auditActionForBulkOperation(request.operation()),
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    private void ensureBulkPermission(
            final AssetBulkRequest request,
            final AuthenticatedUser authenticatedUser
    ) {
        final UserPermission requiredPermission = requiredPermissionForBulkOperation(request);
        if (!authenticatedUser.role().hasPermission(requiredPermission)) {
            throw new AccessDeniedException(
                    "Bulk operation requires permission: " + requiredPermission
            );
        }
    }

    private UserPermission requiredPermissionForBulkOperation(final AssetBulkRequest request) {
        return switch (request.operation()) {
            case "UPDATE_STATUS" -> bulkStatusPermission(request);
            case "UPDATE_LOCATION" -> UserPermission.MANAGE_LOCATIONS;
            case "UPDATE_VENDOR" -> UserPermission.MANAGE_VENDORS;
            case "ADD_TAGS", "REMOVE_TAGS" -> UserPermission.MANAGE_TAGS;
            case "ASSIGN_USER" -> UserPermission.EDIT_ASSETS;
            case "DELETE" -> UserPermission.DELETE_ASSETS;
            default ->
                throw new BadRequestException("Unsupported bulk operation: " + request.operation());
        };
    }

    private UserPermission bulkStatusPermission(final AssetBulkRequest request) {
        final AssetStatus status = AssetStatus.valueOf(stringPayload(request, "status"));
        if (status == AssetStatus.RETIRED || status == AssetStatus.LOST) {
            return UserPermission.DELETE_ASSETS;
        }
        return UserPermission.EDIT_ASSETS;
    }

    private AuditAction auditActionForBulkOperation(final String operation) {
        return switch (operation) {
            case "ADD_TAGS" -> AuditAction.ASSIGN;
            case "REMOVE_TAGS" -> AuditAction.UNASSIGN;
            case "ASSIGN_USER" -> AuditAction.ASSIGN;
            case "DELETE" -> AuditAction.DELETE;
            default -> AuditAction.UPDATE;
        };
    }

    private String stringPayload(AssetBulkRequest request, String key) {
        Object value = request.payload() == null ? null : request.payload().get(key);
        if (value == null || value.toString().isBlank()) {
            throw new BadRequestException(key + " is required");
        }
        return value.toString();
    }

    private UUID uuidPayload(AssetBulkRequest request, String key) {
        return UUID.fromString(stringPayload(request, key));
    }

    private List<UUID> uuidListPayload(AssetBulkRequest request, String key) {
        Object value = request.payload() == null ? null : request.payload().get(key);
        if (!(value instanceof List<?> list)) {
            throw new BadRequestException(key + " is required");
        }
        return list.stream().map(item -> UUID.fromString(item.toString())).toList();
    }

    /** Checks out an available asset from today until the requested return date. */
    @Override
    @Transactional
    public AssetResponse checkout(UUID id, AssetCheckoutRequest request) {
        Asset asset = findAsset(id);
        final AssetResponse oldValues = responseFrom(asset);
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
        final AssetResponse response = responseFrom(asset);
        auditLogService.log(
                AuditAction.CHECKOUT,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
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
        final AssetResponse oldValues = responseFrom(asset);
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
        final AssetResponse response = responseFrom(asset);
        auditLogService.log(
                AuditAction.CHECKIN,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    /** Loads a tenant-scoped asset or throws a consistent not-found exception. */
    private Asset findAsset(UUID id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
    }

    private AssetResponse responseFrom(Asset asset) {
        return AssetResponse.from(
                asset,
                agentDeviceRepository
                        .findByTenantIdAndAssetId(TenantContext.requireTenantId(), asset.getId())
                        .orElse(null)
        );
    }

    private AssetResponse responseFrom(Asset asset, Map<UUID, AgentDevice> devicesByAssetId) {
        return AssetResponse.from(asset, devicesByAssetId.get(asset.getId()));
    }

    private Map<UUID, AgentDevice> devicesByAssetId(List<Asset> assets) {
        final List<UUID> assetIds = assets.stream().map(Asset::getId).toList();
        if (assetIds.isEmpty()) {
            return Map.of();
        }
        return agentDeviceRepository
                .findAllByTenantIdAndAssetIdIn(TenantContext.requireTenantId(), assetIds).stream()
                .collect(
                        java.util.stream.Collectors.toMap(AgentDevice::getAssetId, device -> device)
                );
    }

    private void ensureCanViewAsset(final Asset asset, final AuthenticatedUser authenticatedUser) {
        if (authenticatedUser.role() != UserRole.EMPLOYEE) {
            return;
        }
        if (authenticatedUser.userId().equals(asset.getCheckedOutToId())) {
            return;
        }
        throw new AccessDeniedException("Employees can only view assigned assets");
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

    private void ensureVendorExists(UUID vendorId) {
        if (vendorId != null && !vendorRepository.existsById(vendorId)) {
            throw new ResourceNotFoundException("Vendor not found: " + vendorId);
        }
    }

    private void ensureCanPerformCheckout(UUID checkedOutToId, UUID performedById, User performer) {
        if (checkedOutToId.equals(performedById)) {
            return;
        }
        final boolean canCheckoutForOthers = performer.getRole() == UserRole.OWNER
                || performer.getRole() == UserRole.ADMIN
                || performer.getRole() == UserRole.TECHNICIAN;
        if (!canCheckoutForOthers) {
            throw new ConflictException(
                    "Only an owner, admin, or technician can check out on behalf of another user"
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
                request.warrantyStartDate(),
                request.warrantyEndDate(),
                request.vendorId()
        );
    }

    private Set<Tag> resolveTags(List<UUID> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Set.of();
        }
        final List<Tag> tags = tagRepository.findAllByIdIn(tagIds);
        if (tags.size() != new java.util.HashSet<>(tagIds).size()) {
            throw new ResourceNotFoundException("One or more tags were not found");
        }
        return new LinkedHashSet<>(tags);
    }
}
