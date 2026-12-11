package com.campusfix.config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.campusfix.gateway.LoggingNotificationGateway;
import com.campusfix.gateway.NotificationGateway;
import org.junit.Test;

public class NotificationConfigTest {

    private final NotificationConfig config = new NotificationConfig();

    @Test
    public void notificationGateway_noCredentialsFile_logsOnly() {
        NotificationGateway gateway = config.notificationGateway("", 2);

        assertTrue(gateway instanceof LoggingNotificationGateway);
        assertFalse(gateway.sendPush("device-1", "title", "body"));
    }

    @Test
    public void notificationGateway_missingCredentialsFile_fallsBackToLogging() {
        NotificationGateway gateway = config.notificationGateway("does-not-exist.json", 2);

        assertTrue(gateway instanceof LoggingNotificationGateway);
    }
}
