package com.example.campusfix.push;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.campusfix.R;

/**
 * Shows a ticket update as a system notification. The title comes from the backend and starts
 * with the ticket id, for example "CF-12 assigned"; the text is the ticket's title.
 */
public final class TicketNotifier {

    /** The channel users can switch off in the phone's settings. */
    static final String CHANNEL_ID = "ticket_updates";

    private TicketNotifier() {
    }

    /**
     * Shows one notification. Does nothing when the user has not allowed notifications.
     *
     * @param context any context
     * @param title the title, starting with the ticket id
     * @param text the message text
     */
    public static void show(Context context, String title, String text) {
        if (!allowed(context)) {
            return;
        }
        createChannel(context);
        Intent open = context.getPackageManager()
                .getLaunchIntentForPackage(context.getPackageName());
        PendingIntent onTap = open == null ? null : PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title == null ? context.getString(R.string.push_default_title)
                        : title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(onTap);
        // A new id per notification, so two updates do not replace each other.
        int id = (int) (System.currentTimeMillis() & Integer.MAX_VALUE);
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException e) {
            // The permission was withdrawn between the check and the call; nothing to show.
        }
    }

    private static boolean allowed(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    private static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.push_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.push_channel_description));
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
}
