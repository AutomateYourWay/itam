package com.itam.itam.notification;

import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.notification.dto.NotificationReadRequest;
import com.itam.itam.notification.dto.NotificationResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for notification center. */
@RestController
@RequestMapping("/v1/notifications")
public class NotificationController {

    private final NotificationAppService notificationAppService;

    public NotificationController(NotificationAppService notificationAppService) {
        this.notificationAppService = notificationAppService;
    }

    @GetMapping
    public ApiResponse<List<NotificationResponse>> list() {
        return ApiResponse.success(notificationAppService.list());
    }

    @PostMapping("/read")
    public ApiResponse<List<NotificationResponse>> markRead(
            @RequestBody NotificationReadRequest request
    ) {
        return ApiResponse.success(notificationAppService.markRead(request));
    }
}
