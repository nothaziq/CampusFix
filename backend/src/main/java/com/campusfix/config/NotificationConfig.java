package com.campusfix.config;

import com.campusfix.gateway.FcmNotificationGateway;
import com.campusfix.gateway.FirebasePushClient;
import com.campusfix.gateway.LoggingNotificationGateway;
import com.campusfix.gateway.NotificationGateway;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Chooses how push notifications are sent. With a Firebase service-account file the real
 * FCM gateway is used; without one, notifications are only logged (decision 14).
 */
@Configuration
public class NotificationConfig {

    private static final Logger log = LoggerFactory.getLogger(NotificationConfig.class);

    /**
     * @param credentialsFile path to the Firebase service-account JSON; blank means not configured
     * @param retryLimit      extra attempts after a failed push
     * @return the gateway the rest of the backend uses
     */
    @Bean
    public NotificationGateway notificationGateway(
            @Value("${campusfix.fcm.credentials-file:}") String credentialsFile,
            @Value("${campusfix.notifications.retry-limit:2}") int retryLimit) {
        if (credentialsFile == null || credentialsFile.isBlank()) {
            log.info("FCM not configured, notifications will be logged only");
            return new LoggingNotificationGateway();
        }
        try (InputStream in = new FileInputStream(credentialsFile)) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in))
                    .build();
            FirebaseApp app = FirebaseApp.initializeApp(options);
            log.info("FCM configured, retry limit {}", retryLimit);
            return new FcmNotificationGateway(new FirebasePushClient(app), retryLimit);
        } catch (IOException ex) {
            log.error("Could not read FCM credentials from {}, notifications will be logged only",
                    credentialsFile, ex);
            return new LoggingNotificationGateway();
        }
    }
}
