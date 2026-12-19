package com.example.campusfix.data.network;

import com.example.campusfix.data.model.DeviceTokenRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.POST;

/** The device endpoint of the backend, described for Retrofit. */
public interface DeviceApiService {

    /** Saves this phone's push token for the signed-in user; the backend answers 204. */
    @POST("api/devices/token")
    Call<Void> registerToken(@Body DeviceTokenRequest body);

    /** Forgets this phone's push token for the signed-in user; the backend answers 204. */
    @DELETE("api/devices/token")
    Call<Void> clearToken();
}
