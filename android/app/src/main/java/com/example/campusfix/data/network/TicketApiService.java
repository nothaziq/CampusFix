package com.example.campusfix.data.network;

import com.example.campusfix.data.model.Comment;
import com.example.campusfix.data.model.CommentRequest;
import com.example.campusfix.data.model.ConfirmRequest;
import com.example.campusfix.data.model.ReopenRequest;
import com.example.campusfix.data.model.TicketCreated;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.model.TicketSummary;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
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

    /** Reports a new issue. A null image part is left out of the request. */
    @Multipart
    @POST("api/tickets")
    Call<TicketCreated> create(@Part("title") RequestBody title,
                               @Part("description") RequestBody description,
                               @Part("building") RequestBody building,
                               @Part("floor") RequestBody floor,
                               @Part("room") RequestBody room,
                               @Part("category") RequestBody category,
                               @Part MultipartBody.Part image);

    /** Gets one ticket with its full detail and status timeline. */
    @GET("api/tickets/{id}")
    Call<TicketDetail> get(@Path("id") long id);

    /** Adds a comment to a ticket and returns the saved comment. */
    @POST("api/tickets/{id}/comments")
    Call<Comment> addComment(@Path("id") long id, @Body CommentRequest body);

    /** Confirms a resolved ticket with a rating and returns the updated ticket. */
    @POST("api/tickets/{id}/confirm")
    Call<TicketDetail> confirm(@Path("id") long id, @Body ConfirmRequest body);

    /** The assigned staff member starts work; returns the ticket, now IN_PROGRESS. */
    @POST("api/tickets/{id}/start")
    Call<TicketDetail> start(@Path("id") long id);

    /**
     * The assigned staff member resolves an IN_PROGRESS ticket with a note and an optional
     * photo of the finished work. A null image part is left out of the request.
     */
    @Multipart
    @POST("api/tickets/{id}/resolve")
    Call<TicketDetail> resolve(@Path("id") long id, @Part("note") RequestBody note,
                               @Part MultipartBody.Part image);

    /** Reopens a resolved ticket with a reason and returns the updated ticket. */
    @POST("api/tickets/{id}/reopen")
    Call<TicketDetail> reopen(@Path("id") long id, @Body ReopenRequest body);
}