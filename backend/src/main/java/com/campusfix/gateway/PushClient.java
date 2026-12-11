package com.campusfix.gateway;

/**
 * Adaptee side of the Adapter pattern: one raw call to the push provider, with no retries.
 * The Firebase implementation wraps the Firebase Admin SDK; tests pass in a lambda.
 */
@FunctionalInterface
public interface PushClient {

    /**
     * Sends one message once.
     *
     * @param deviceToken the device's push token
     * @param title       the notification title
     * @param body        the notification text
     * @throws PushDeliveryException if the provider refused or could not be reached
     */
    void send(String deviceToken, String title, String body) throws PushDeliveryException;
}
