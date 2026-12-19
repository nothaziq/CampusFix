package com.campusfix.api;

import com.campusfix.control.NotificationController;

import com.campusfix.dto.DeviceTokenRequest;
import com.campusfix.dto.NotificationView;

import java.util.List;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Thin REST layer for in-app notifications. The user always comes from the token. */
@RestController
@RequestMapping("/api")
public class NotificationApi {

    private final NotificationController notifications;

    /**
     * @param notifications the notification and device-token operations
     */
    public NotificationApi(NotificationController notifications) {
        this.notifications = notifications;
    }

    /** Lists the caller's notifications, newest first. */
    @GetMapping("/notifications")
    public List<NotificationView> list(@AuthenticationPrincipal Long userId) {
        return notifications.getUserNotifications(userId);
    }

    /** Saves the caller's phone push token and answers 204. */
    @PostMapping("/devices/token")
    public ResponseEntity<Void> registerDevice(@AuthenticationPrincipal Long userId,
                                               @RequestBody DeviceTokenRequest request) {
        notifications.registerDeviceToken(userId, request.token());
        return ResponseEntity.noContent().build();
    }

    /** Forgets the caller's phone push token and answers 204. Called when the user logs out. */
    @DeleteMapping("/devices/token")
    public ResponseEntity<Void> clearDevice(@AuthenticationPrincipal Long userId) {
        notifications.clearDeviceToken(userId);
        return ResponseEntity.noContent().build();
    }
}
