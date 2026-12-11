package com.campusfix.gateway;

/**
 * Target interface of the Adapter pattern for push notifications. The rest of the backend
 * only talks to this interface, so the push provider (Firebase Cloud Messaging today) can be
 * swapped by writing one new class.
 */
public interface NotificationGateway {

    /**
     * Sends one push notification to one device. A failure never throws: the ticket change
     * that caused the notification is already saved and must not be undone (NFR3).
     *
     * @param deviceToken the device's push token, from the Android app
     * @param title       short title, for example "CF-1024 assigned"
     * @param body        one-line message
     * @return true if the provider accepted the message, false if it could not be delivered
     */
    boolean sendPush(String deviceToken, String title, String body);
}
