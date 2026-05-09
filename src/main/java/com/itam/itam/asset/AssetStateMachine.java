package com.itam.itam.asset;

import com.itam.itam.common.error.ConflictException;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/** Centralizes allowed lifecycle transitions for assets. */
final class AssetStateMachine {

  private static final Set<AssetStatus> CHECKOUT_SOURCES =
      EnumSet.of(AssetStatus.AVAILABLE, AssetStatus.RESERVED);
  private static final Set<AssetStatus> RESERVATION_BLOCKED_STATUSES =
      EnumSet.of(AssetStatus.REPAIR, AssetStatus.RETIRED);

  private AssetStateMachine() {}

  /** Ensures an asset can move from its current status into checked-out state. */
  static void requireCanCheckout(AssetStatus currentStatus) {
    if (!CHECKOUT_SOURCES.contains(currentStatus)) {
      throw new ConflictException(
          "Asset cannot be checked out from status "
              + currentStatus
              + ". Expected AVAILABLE or RESERVED");
    }
  }

  /** Ensures an asset can be reserved for the supplied time window. */
  static void requireCanReserve(
      AssetStatus currentStatus,
      Instant checkoutFrom,
      Instant checkoutUntil,
      Instant dateFrom,
      Instant dateTo) {
    if (RESERVATION_BLOCKED_STATUSES.contains(currentStatus)) {
      throw new ConflictException("Asset cannot be reserved from status " + currentStatus);
    }
    if (currentStatus == AssetStatus.CHECKED_OUT
        && overlaps(checkoutFrom, checkoutUntil, dateFrom, dateTo)) {
      throw new ConflictException("Asset is checked out during the requested reservation window");
    }
  }

  /** Ensures an asset can move from checked-out state back into available inventory. */
  static void requireCanCheckin(AssetStatus currentStatus) {
    if (currentStatus != AssetStatus.CHECKED_OUT) {
      throw new ConflictException(
          "Asset cannot be checked in from status " + currentStatus + ". Expected CHECKED_OUT");
    }
  }

  private static boolean overlaps(
      Instant existingFrom, Instant existingTo, Instant requestedFrom, Instant requestedTo) {
    return existingFrom != null
        && existingTo != null
        && existingFrom.isBefore(requestedTo)
        && existingTo.isAfter(requestedFrom);
  }
}
