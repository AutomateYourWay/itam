package com.itam.itam.asset;

import com.itam.itam.common.notification.NotificationService;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.reservation.Reservation;
import com.itam.itam.reservation.ReservationRepository;
import com.itam.itam.reservation.ReservationStatus;
import com.itam.itam.tenant.Tenant;
import com.itam.itam.tenant.TenantRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Daily automation for reservation expiry and overdue checkout management. */
@Service
public class AssetLifecycleJob {

    private final AssetRepository assetRepository;
    private final ReservationRepository reservationRepository;
    private final TenantRepository tenantRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    public AssetLifecycleJob(
            final AssetRepository assetRepository,
            final ReservationRepository reservationRepository,
            final TenantRepository tenantRepository,
            final NotificationService notificationService,
            final Clock clock
    ) {
        this.assetRepository = assetRepository;
        this.reservationRepository = reservationRepository;
        this.tenantRepository = tenantRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 1 * * *", zone = "UTC")
    @Transactional
    public void runDailyLifecycleMaintenance() {
        final Instant now = Instant.now(clock);
        for (final Tenant tenant : tenantRepository.findAll()) {
            try {
                TenantContext.setTenant(tenant);
                expireReservations(now);
                markAndEscalateOverdueCheckouts(now, tenant.getOverdueEscalationDays());
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void expireReservations(final Instant now) {
        final List<Reservation> expired = reservationRepository
                .findAllByStatusAndDateFromBefore(ReservationStatus.RESERVED, now);
        for (final Reservation reservation : expired) {
            reservation.expire();
            notificationService.reservationExpired(reservation);
        }
    }

    private void markAndEscalateOverdueCheckouts(
            final Instant now,
            final int overdueEscalationDays
    ) {
        for (final Asset asset : assetRepository
                .findAllByStatusAndCheckoutUntilBefore(AssetStatus.CHECKED_OUT, now)) {
            notificationService.checkoutBecameOverdue(asset);
            final Instant escalationTime = asset.getCheckoutUntil()
                    .plus(Duration.ofDays(overdueEscalationDays));
            if (!now.isBefore(escalationTime)) {
                notificationService.overdueCheckoutEscalated(asset);
            }
        }
    }
}
