package com.example.campusfix.data.network;

import com.example.campusfix.data.model.AssignRequest;
import com.example.campusfix.data.model.RejectRequest;
import com.example.campusfix.data.model.StaffSummary;
import com.example.campusfix.data.model.TicketDetail;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** The admin endpoints of the backend, described for Retrofit. */
public interface AdminApiService {

    /** Lists the staff members, available ones first. */
    @GET("api/admin/staff")
    Call<List<StaffSummary>> staff();

    /** Assigns an UNDER_REVIEW ticket to a staff member and returns the updated ticket. */
    @POST("api/admin/tickets/{id}/assign")
    Call<TicketDetail> assign(@Path("id") long id, @Body AssignRequest body);

    /** Rejects an UNDER_REVIEW ticket with a reason and returns the updated ticket. */
    @POST("api/admin/tickets/{id}/reject")
    Call<TicketDetail> reject(@Path("id") long id, @Body RejectRequest body);
}