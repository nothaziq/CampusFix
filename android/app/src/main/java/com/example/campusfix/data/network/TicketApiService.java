package com.example.campusfix.data.network;

import com.example.campusfix.data.model.TicketSummary;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** The ticket endpoints of the backend, described for Retrofit. */
public interface TicketApiService {

    /**
     * Lists the tickets the signed-in user may see.
     *
     * @param status only tickets in this status, for example "ASSIGNED"; null for all
     */
    @GET("api/tickets")
    Call<List<TicketSummary>> list(@Query("status") String status);
}