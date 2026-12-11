package com.campusfix.gateway;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

public class FcmNotificationGatewayTest {

    private static final int RETRY_LIMIT = 2;

    /** A push client that fails a given number of times, then succeeds. */
    private static PushClient failingTimes(int failures, AtomicInteger attempts) {
        return (token, title, body) -> {
            if (attempts.incrementAndGet() <= failures) {
                throw new PushDeliveryException("FCM unavailable");
            }
        };
    }

    @Test
    public void sendPush_failsTwiceThenSucceeds_retriesAndDelivers() {
        AtomicInteger attempts = new AtomicInteger();
        NotificationGateway gateway =
                new FcmNotificationGateway(failingTimes(2, attempts), RETRY_LIMIT);

        boolean delivered = gateway.sendPush("device-1", "CF-1024 assigned", "Plumber assigned");

        assertTrue(delivered);
        assertEquals(3, attempts.get());
    }

    @Test
    public void sendPush_alwaysFails_stopsAfterRetryLimitAndReturnsFalse() {
        AtomicInteger attempts = new AtomicInteger();
        NotificationGateway gateway =
                new FcmNotificationGateway(failingTimes(Integer.MAX_VALUE, attempts), RETRY_LIMIT);

        boolean delivered = gateway.sendPush("device-1", "CF-1024 assigned", "Plumber assigned");

        assertFalse(delivered);
        assertEquals(1 + RETRY_LIMIT, attempts.get());
    }

    @Test
    public void sendPush_succeedsFirstTime_sendsOnce() {
        AtomicInteger attempts = new AtomicInteger();
        NotificationGateway gateway =
                new FcmNotificationGateway(failingTimes(0, attempts), RETRY_LIMIT);

        assertTrue(gateway.sendPush("device-1", "title", "body"));
        assertEquals(1, attempts.get());
    }

    @Test
    public void sendPush_noDeviceToken_returnsFalseWithoutCallingFcm() {
        AtomicInteger attempts = new AtomicInteger();
        NotificationGateway gateway =
                new FcmNotificationGateway(failingTimes(0, attempts), RETRY_LIMIT);

        assertFalse(gateway.sendPush(null, "title", "body"));
        assertEquals(0, attempts.get());
    }
}
