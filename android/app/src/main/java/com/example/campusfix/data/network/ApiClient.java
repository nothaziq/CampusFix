package com.example.campusfix.data.network;

import android.content.Context;
import com.example.campusfix.data.session.SessionManager;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Builds the one Retrofit client the whole app shares. */
public final class ApiClient {

    /**
     * Address of the backend. 10.0.2.2 is how the Android emulator reaches the
     * laptop it runs on. A real phone needs the laptop's Wi-Fi address instead.
     */
    private static final String BASE_URL = "http://10.0.2.2:8080/";
    private static final long TIMEOUT_SECONDS = 15;

    private static Retrofit retrofit;

    private ApiClient() {
    }

    /** @return the shared Retrofit instance, created on first use */
    public static synchronized Retrofit get(Context context) {
        if (retrofit == null) {
            SessionManager session = new SessionManager(context);
            // BASIC logs only the method, address and status, never passwords or tokens.
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new AuthInterceptor(session))
                    .addInterceptor(logging)
                    .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .build();
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    /** @return the auth endpoints */
    public static AuthApiService auth(Context context) {
        return get(context).create(AuthApiService.class);
    }

    /** @return the ticket endpoints */
    public static TicketApiService tickets(Context context) {
        return get(context).create(TicketApiService.class);
    }
}