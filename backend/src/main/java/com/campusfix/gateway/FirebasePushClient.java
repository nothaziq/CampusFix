package com.campusfix.gateway;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;

/** Sends one message through the Firebase Admin SDK. Retries are done by the gateway. */
public class FirebasePushClient implements PushClient {

    private final FirebaseMessaging messaging;

    /**
     * @param app a Firebase app initialised with the service-account credentials
     */
    public FirebasePushClient(FirebaseApp app) {
        this.messaging = FirebaseMessaging.getInstance(app);
    }

    @Override
    public void send(String deviceToken, String title, String body) throws PushDeliveryException {
        Message message = Message.builder()
                .setToken(deviceToken)
                .setNotification(Notification.builder().setTitle(title).setBody(body).build())
                .build();
        try {
            messaging.send(message);
        } catch (FirebaseMessagingException ex) {
            throw new PushDeliveryException("FCM refused the message", ex);
        }
    }
}
