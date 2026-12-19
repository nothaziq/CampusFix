package com.example.campusfix.push;

import android.content.Context;
import android.util.Log;

import com.example.campusfix.data.model.DeviceTokenRequest;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.DeviceApiService;
import com.example.campusfix.data.session.SessionManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Sends this phone's Firebase push token to the backend, so the backend knows where to send
 * ticket updates for the signed-in user. Called after login and whenever Firebase issues a new
 * token. Without google-services.json Firebase is not set up and nothing is sent.
 */
public final class PushTokenSender {

    private static final String TAG = "CampusFixPush";

    /** How long logging out waits for the backend before it carries on without it. */
    private static final long LOGOUT_WAIT_SECONDS = 3;

    private PushTokenSender() {
    }

    /**
     * Asks Firebase for the current token and sends it, if someone is signed in.
     *
     * @param context any context
     */
    public static void sendCurrentToken(Context context) {
        Context app = context.getApplicationContext();
        if (FirebaseApp.getApps(app).isEmpty()) {
            Log.d(TAG, "Firebase is not configured, push token not sent");
            return;
        }
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> send(app, token))
                .addOnFailureListener(error -> Log.w(TAG, "Could not get a push token", error));
    }

    /**
     * Sends a token Firebase has just issued, if someone is signed in.
     *
     * @param context any context
     * @param token the new token
     */
    public static void send(Context context, String token) {
        Context app = context.getApplicationContext();
        if (token == null || token.isEmpty() || !new SessionManager(app).isLoggedIn()) {
            return;
        }
        ApiClient.get(app).create(DeviceApiService.class)
                .registerToken(new DeviceTokenRequest(token))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        Log.d(TAG, "Push token sent, HTTP " + response.code());
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Log.w(TAG, "Push token not sent; it is sent again at the next login", t);
                    }
                });
    }

    /**
     * Makes this phone stop receiving pushes for the signed-in user: the backend forgets the
     * token, then Firebase deletes it. Call this before clearing the session, because the
     * request needs the login token. The waiting is short, so logging out stays quick offline.
     *
     * @param context any context
     * @param whenDone runs on the main thread when this has finished or given up
     */
    public static void forgetToken(Context context, Runnable whenDone) {
        Context app = context.getApplicationContext();
        if (!new SessionManager(app).isLoggedIn()) {
            whenDone.run();
            return;
        }
        Call<Void> call = ApiClient.get(app).create(DeviceApiService.class).clearToken();
        call.timeout().timeout(LOGOUT_WAIT_SECONDS, TimeUnit.SECONDS);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                Log.d(TAG, "Push token removed, HTTP " + response.code());
                deleteFirebaseToken(app);
                whenDone.run();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Log.w(TAG, "Push token not removed on the server", t);
                deleteFirebaseToken(app);
                whenDone.run();
            }
        });
    }

    /** Throws away this phone's token, so Firebase issues a new one for the next login. */
    private static void deleteFirebaseToken(Context app) {
        if (!FirebaseApp.getApps(app).isEmpty()) {
            FirebaseMessaging.getInstance().deleteToken();
        }
    }
}
