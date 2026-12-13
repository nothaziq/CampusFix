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
        if (notification == null) {
            Log.d(TAG, "Push without a notification part ignored");
            return;
        }
        // While the app is in the background Android shows the notification itself; this
        // method runs when the app is open, so the app shows it.
        TicketNotifier.show(this, notification.getTitle(), notification.getBody());
    }

    @Override
    public void onNewToken(@NonNull String token) {
        Log.d(TAG, "New push token received");
    }
}
