package com.itam.itam.notification;

import com.itam.itam.notification.dto.NotificationReadRequest;
import com.itam.itam.notification.dto.NotificationResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Application service for notification center APIs. */
@Service
@Transactional(readOnly = true)
public class NotificationAppService {

    private final NotificationRepository notificationRepository;

    public NotificationAppService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public List<NotificationResponse> list() {
        return notificationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(NotificationResponse::from).toList();
    }

    @Transactional
    public List<NotificationResponse> markRead(NotificationReadRequest request) {
        List<Notification> notifications = notificationRepository
                .findAllByIdIn(request.notificationIds());
        notifications.forEach(Notification::markRead);
        return notifications.stream().map(NotificationResponse::from).toList();
    }
}
