package com.itam.itam.notification.dto;

import java.util.List;
import java.util.UUID;

/** Request payload for marking notifications read. */
public record NotificationReadRequest(List<UUID> notificationIds) {}
