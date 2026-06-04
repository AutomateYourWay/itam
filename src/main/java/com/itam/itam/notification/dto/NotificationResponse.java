package com.itam.itam.notification.dto;

import com.itam.itam.notification.Notification;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Response payload for a notification. */
public record NotificationResponse(
        UUID id, UUID tenantId, UUID userId, String type, String title, String message,
        String resourceType, UUID resourceId, Integer thresholdDays, LocalDate notificationDate,
        boolean read, Instant createdAt
) {

    public static NotificationResponse from(final Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTenantId(),
                notification.getUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getResourceType(),
                notification.getResourceId(),
                notification.getThresholdDays(),
                notification.getNotificationDate(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
