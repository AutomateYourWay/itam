package com.itam.itam.notification;

import com.itam.itam.asset.Asset;
import com.itam.itam.common.notification.NotificationService;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.reservation.Reservation;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/** Stores lifecycle notifications for the in-app notification center. */
@Service
public class PersistentNotificationService implements NotificationService {

    private final NotificationRepository notificationRepository;

    public PersistentNotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void checkoutBecameOverdue(Asset asset) {
        create("CHECKOUT_OVERDUE", "Checkout overdue", asset.getName() + " is overdue.");
    }

    @Override
    public void overdueCheckoutEscalated(Asset asset) {
        create(
                "CHECKOUT_ESCALATED",
                "Overdue checkout escalated",
                asset.getName() + " needs attention."
        );
    }

    @Override
    public void reservationExpired(Reservation reservation) {
        create(
                "RESERVATION_EXPIRED",
                "Reservation expired",
                "Reservation " + reservation.getId() + " expired."
        );
    }

    @Override
    public void assetReturnedDamaged(Asset asset) {
        create(
                "ASSET_DAMAGED",
                "Asset returned damaged",
                asset.getName() + " was returned damaged."
        );
    }

    public void create(String type, String title, String message) {
        notificationRepository.save(
                new Notification(TenantContext.requireTenantId(), null, type, title, message)
        );
    }

    public boolean createGenerated(
            final String type,
            final String title,
            final String message,
            final String resourceType,
            final UUID resourceId,
            final int thresholdDays,
            final LocalDate notificationDate
    ) {
        final UUID tenantId = TenantContext.requireTenantId();
        final boolean exists = notificationRepository
                .existsByTenantIdAndTypeAndResourceTypeAndResourceIdAndThresholdDaysAndNotificationDate(
                        tenantId,
                        type,
                        resourceType,
                        resourceId,
                        thresholdDays,
                        notificationDate
                );

        if (exists) {
            return false;
        }

        try {
            notificationRepository.saveAndFlush(
                    new Notification(
                            tenantId,
                            null,
                            type,
                            title,
                            message,
                            resourceType,
                            resourceId,
                            thresholdDays,
                            notificationDate
                    )
            );
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }
}
