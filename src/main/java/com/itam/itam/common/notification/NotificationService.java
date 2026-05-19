package com.itam.itam.common.notification;

import com.itam.itam.asset.Asset;
import com.itam.itam.reservation.Reservation;

/**
 * Boundary for user/admin notifications triggered by asset lifecycle
 * automation.
 */
public interface NotificationService {

    void checkoutBecameOverdue(Asset asset);

    void overdueCheckoutEscalated(Asset asset);

    void reservationExpired(Reservation reservation);

    void assetReturnedDamaged(Asset asset);
}
