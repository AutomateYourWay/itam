package com.itam.itam.reservation;

import com.itam.itam.reservation.dto.AvailabilityResponse;
import com.itam.itam.reservation.dto.ReservationFilter;
import com.itam.itam.reservation.dto.ReservationRequest;
import com.itam.itam.reservation.dto.ReservationResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST API for tenant-scoped asset reservation operations. */
@RestController
@RequestMapping("/v1")
@Tag(name = "Reservations", description = "Tenant-scoped asset reservation management.")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(final ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /** Returns reservations for an asset in the current tenant scope. */
    @GetMapping("/assets/{assetId}/reservations")
    @Operation(summary = "List asset reservations")
    public ApiResponse<List<ReservationResponse>> listForAsset(@PathVariable final UUID assetId) {
        return ApiResponse.success(reservationService.listForAsset(assetId));
    }

    /**
     * Filters reservations by optional asset, user, location, and date window
     * criteria.
     */
    @GetMapping("/reservations/filter")
    @Operation(summary = "Filter reservations")
    public ApiResponse<List<ReservationResponse>> filter(
            @ParameterObject @ModelAttribute final ReservationFilter filter
    ) {
        return ApiResponse.success(reservationService.filter(filter));
    }

    /**
     * Returns a reservation for an asset by UUID within the current tenant scope.
     */
    @GetMapping("/assets/{assetId}/reservations/{reservationId}")
    @Operation(summary = "Get an asset reservation")
    public ApiResponse<ReservationResponse> get(
            @PathVariable final UUID assetId,
            @PathVariable final UUID reservationId
    ) {
        return ApiResponse.success(reservationService.get(assetId, reservationId));
    }

    /** Checks asset availability without changing asset or reservation state. */
    @GetMapping("/assets/{assetId}/availability")
    @Operation(summary = "Check asset availability", description = "Read-only check for an asset/date range. Considers lifecycle state, active checkout fields on the asset, and RESERVED reservations.")
    public ApiResponse<AvailabilityResponse> availability(
            @PathVariable final UUID assetId,
            @RequestParam final Instant dateFrom,
            @RequestParam final Instant dateTo
    ) {
        return ApiResponse.success(reservationService.availability(assetId, dateFrom, dateTo));
    }

    /** Reserves an asset for a user and requested time window. */
    @PostMapping("/assets/{assetId}/reservations")
    @Operation(summary = "Reserve an asset", description = "Creates a RESERVED reservation. Reservations do not change asset state and only conflict with other RESERVED reservations or active checkout fields.")
    public ResponseEntity<ApiResponse<ReservationResponse>> reserve(
            @PathVariable final UUID assetId,
            @Valid @RequestBody final ReservationRequest request
    ) {
        final ReservationResponse response = reservationService.reserve(assetId, request);
        return ResponseEntity
                .created(URI.create("/api/v1/assets/" + assetId + "/reservations/" + response.id()))
                .body(ApiResponse.success(response));
    }

    /** Cancels a reserved reservation and frees its date range. */
    @PostMapping("/assets/{assetId}/reservations/{reservationId}/cancel")
    @Operation(summary = "Cancel a reservation", description = "Cancels a RESERVED reservation. Fulfilled, expired, or already-cancelled reservations cannot be cancelled.")
    public ApiResponse<ReservationResponse> cancel(
            @PathVariable final UUID assetId,
            @PathVariable final UUID reservationId
    ) {
        return ApiResponse.success(reservationService.cancel(assetId, reservationId));
    }
}
