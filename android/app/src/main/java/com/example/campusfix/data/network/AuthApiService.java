package com.example.campusfix.data.network;

import com.example.campusfix.data.model.LoginRequest;
import com.example.campusfix.data.model.LoginResponse;
import com.example.campusfix.data.model.RegisterRequest;
import com.example.campusfix.data.model.RegisteredUser;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** The auth endpoints of the backend, described for Retrofit. */
public interface AuthApiService {

    @POST("api/auth/register")
    Call<RegisteredUser> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);
}