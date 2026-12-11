package com.campusfix.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Used when FCM is not configured (no service-account file), for example on a laptop or in CI.
 * It writes the notification to the log instead of sending it, so everything else keeps
 * working without Firebase.
 */
public class LoggingNotificationGateway implements NotificationGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationGateway.class);

    @Override
    public boolean sendPush(String deviceToken, String title, String body) {
        log.info("FCM not configured, push not sent: '{}' - {}", title, body);
        return false;
    }
}
