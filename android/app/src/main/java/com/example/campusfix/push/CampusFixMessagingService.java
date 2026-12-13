package com.example.campusfix.push;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Receives push messages from Firebase Cloud Messaging. The backend sends one whenever a
 * ticket changes status (FR12), for example "CF-12 assigned".
 */
public class CampusFixMessagingService extends FirebaseMessagingService {

    private static final String TAG = "CampusFixPush";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        RemoteMessage.Notification notification = message.getNotification();
        Log.d(TAG, "Push received: " + (notification == null ? "(data only)"
                : notification.getTitle()));
    }

    @Override
    public void onNewToken(@NonNull String token) {
        Log.d(TAG, "New push token received");
    }
}
