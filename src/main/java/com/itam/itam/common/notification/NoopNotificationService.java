package com.itam.itam.common.notification;

import com.itam.itam.asset.Asset;
import com.itam.itam.reservation.Reservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Logs lifecycle notifications until a real mail/chat provider is wired in. */
@Service
class NoopNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NoopNotificationService.class);

    @Override
    public void checkoutBecameOverdue(Asset asset) {
        log.info("Asset {} checkout became overdue", asset.getId());
    }

    @Override
    public void overdueCheckoutEscalated(Asset asset) {
        log.info("Asset {} overdue checkout escalation triggered", asset.getId());
    }

    @Override
    public void reservationExpired(Reservation reservation) {
        log.info("Reservation {} expired", reservation.getId());
    }

    @Override
    public void assetReturnedDamaged(Asset asset) {
        log.info("Asset {} returned damaged", asset.getId());
    }
}
