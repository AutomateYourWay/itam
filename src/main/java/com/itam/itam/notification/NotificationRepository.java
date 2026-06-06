package com.itam.itam.notification;

import java.util.Collection;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence access for tenant-scoped notifications. */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findAllByOrderByCreatedAtDesc();

    List<Notification> findAllByIdIn(Collection<UUID> ids);

    boolean existsByTenantIdAndTypeAndResourceTypeAndResourceIdAndThresholdDaysAndNotificationDate(
            UUID tenantId,
            String type,
            String resourceType,
            UUID resourceId,
            Integer thresholdDays,
            LocalDate notificationDate
    );
}
