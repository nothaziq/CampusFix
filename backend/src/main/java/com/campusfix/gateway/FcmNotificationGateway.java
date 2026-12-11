package com.campusfix.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter from our {@link NotificationGateway} to Firebase Cloud Messaging. It adds what the
 * raw push call lacks: a retry limit, and turning a failure into a false return value so a
 * push problem never breaks the ticket change that caused it.
 */
public class FcmNotificationGateway implements NotificationGateway {

    private static final Logger log = LoggerFactory.getLogger(FcmNotificationGateway.class);

    private final PushClient client;
    private final int retryLimit;

    /**
     * @param client     the raw push call
     * @param retryLimit extra attempts after the first one fails; must not be negative
     */
    public FcmNotificationGateway(PushClient client, int retryLimit) {
        if (client == null) {
            throw new IllegalArgumentException("client must not be null");
        }
        if (retryLimit < 0) {
            throw new IllegalArgumentException("retryLimit must not be negative");
        }
        this.client = client;
        this.retryLimit = retryLimit;
    }

    @Override
    public boolean sendPush(String deviceToken, String title, String body) {
        if (deviceToken == null || deviceToken.isBlank()) {
            log.debug("No device token, push '{}' skipped", title);
            return false;
        }
        int maxAttempts = 1 + retryLimit;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                client.send(deviceToken, title, body);
                log.debug("Push '{}' delivered on attempt {}", title, attempt);
                return true;
            } catch (PushDeliveryException ex) {
                log.warn("Push '{}' failed on attempt {} of {}: {}", title, attempt,
                        maxAttempts, ex.getMessage());
            }
        }
        log.error("Push '{}' given up after {} attempts", title, maxAttempts);
        return false;
    }
}
