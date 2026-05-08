package com.itam.itam.asset;

import com.itam.itam.common.error.ConflictException;
import java.util.EnumSet;
import java.util.Set;

/** Centralizes allowed lifecycle transitions for assets. */
final class AssetStateMachine {

  private static final Set<AssetStatus> CHECKOUT_SOURCES =
      EnumSet.of(AssetStatus.AVAILABLE, AssetStatus.RESERVED);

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
}
