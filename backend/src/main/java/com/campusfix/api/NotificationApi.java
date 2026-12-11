package com.campusfix.api;

import com.campusfix.control.NotificationController;
import com.campusfix.dto.NotificationView;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Thin REST layer for in-app notifications. The user always comes from the token. */
@RestController
@RequestMapping("/api")
public class NotificationApi {

    private final NotificationController notifications;

    public NotificationApi(NotificationController notifications) {
        this.notifications = notifications;
    }

    /** Lists the caller's notifications, newest first. */
    @GetMapping("/notifications")
    public List<NotificationView> list(@AuthenticationPrincipal Long userId) {
        return notifications.getUserNotifications(userId);
    }
}
