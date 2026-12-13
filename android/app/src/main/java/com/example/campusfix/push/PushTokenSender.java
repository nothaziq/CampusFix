package com.example.campusfix.push;

import android.content.Context;
import android.util.Log;

import com.example.campusfix.data.model.DeviceTokenRequest;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.DeviceApiService;
import com.example.campusfix.data.session.SessionManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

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
}
