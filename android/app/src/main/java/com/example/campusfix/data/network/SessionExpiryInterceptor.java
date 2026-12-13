package com.example.campusfix.data.network;

import android.content.Context;
import android.content.Intent;

import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.ui.auth.LoginActivity;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Sends the user back to Login when the server rejects a saved token. */
public class SessionExpiryInterceptor implements Interceptor {

    private final Context context;
    private final SessionManager session;

    public SessionExpiryInterceptor(Context context, SessionManager session) {
        this.context = context.getApplicationContext();
        this.session = session;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        Response response = chain.proceed(request);
        boolean hadToken = request.header("Authorization") != null;
        if (response.code() == 401 && hadToken && session.isLoggedIn()) {
            session.clear();
            context.startActivity(new Intent(context, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        }
        return response;
    }
}