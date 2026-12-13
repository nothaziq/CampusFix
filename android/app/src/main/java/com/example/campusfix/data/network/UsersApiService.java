package com.example.campusfix.data.network;

import com.example.campusfix.data.model.CreateStaffRequest;
import com.example.campusfix.data.model.StaffSummary;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** The user-management endpoints of the backend, described for Retrofit. */
public interface UsersApiService {

    /** Creates a staff account and returns it. */
    @POST("api/admin/users")
    Call<StaffSummary> createStaff(@Body CreateStaffRequest body);

    /** Deactivates an account. The server answers 204 with no body. */
    @PATCH("api/admin/users/{id}/deactivate")
    Call<Void> deactivate(@Path("id") long id);
}