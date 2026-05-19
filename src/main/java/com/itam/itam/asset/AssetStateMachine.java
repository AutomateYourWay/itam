package com.itam.itam.asset;

import com.itam.itam.common.error.ConflictException;
import java.util.EnumSet;
import java.util.Set;

/** Centralizes allowed lifecycle transitions for assets. */
final class AssetStateMachine {

    private static final Set<AssetStatus> CHECKOUT_SOURCES = EnumSet.of(AssetStatus.AVAILABLE);

    private AssetStateMachine() {
    }

    /** Ensures an asset can move from its current status into checked-out state. */
    static void requireCanCheckout(AssetStatus currentStatus) {
        if (!CHECKOUT_SOURCES.contains(currentStatus)) {
            throw new ConflictException(
                    "Asset cannot be checked out from status " + currentStatus
                            + ". Expected AVAILABLE"
            );
        }
    }

    /**
     * Ensures an asset can move from checked-out state back into available
     * inventory.
     */
    static void requireCanCheckin(AssetStatus currentStatus) {
        if (currentStatus != AssetStatus.CHECKED_OUT) {
            throw new ConflictException(
                    "Asset cannot be checked in from status " + currentStatus
                            + ". Expected CHECKED_OUT"
            );
        }
    }

    static void requireCanReserve(AssetStatus currentStatus) {
        if (currentStatus == AssetStatus.MAINTENANCE || currentStatus == AssetStatus.RETIRED) {
            throw new ConflictException("Asset cannot be reserved from status " + currentStatus);
        }
    }
}
