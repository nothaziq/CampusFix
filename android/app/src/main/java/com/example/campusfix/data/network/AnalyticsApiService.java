package com.example.campusfix.data.network;

import com.example.campusfix.data.model.AnalyticsReport;

import retrofit2.Call;
import retrofit2.http.GET;

/** The analytics endpoint of the backend, described for Retrofit. */
public interface AnalyticsApiService {

    /** Gets the counts by status and category and the average resolution time. */
    @GET("api/admin/analytics")
    Call<AnalyticsReport> report();
}