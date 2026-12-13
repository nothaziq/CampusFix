package com.example.campusfix.data.repository;

import com.example.campusfix.data.model.AssignRequest;
import com.example.campusfix.data.model.RejectRequest;
import com.example.campusfix.data.model.StaffSummary;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.AdminApiService;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.ApiResults;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Runs the admin requests and reports progress as ApiResult values. */
public class AdminRepository {

    /** Receives each state of a request: first loading, then success or error. */
    public interface Listener<T> {
        void onResult(ApiResult<T> result);
    }

    private final AdminApiService api;
    private final String fallbackMessage;
    private final String networkMessage;

    /**
     * @param api the admin endpoints
     * @param fallbackMessage shown when the server's own message cannot be read
     * @param networkMessage shown when the server cannot be reached
     */
    public AdminRepository(AdminApiService api, String fallbackMessage,
                           String networkMessage) {
        this.api = api;
        this.fallbackMessage = fallbackMessage;
        this.networkMessage = networkMessage;
    }

    /**
     * Loads the staff members.
     *
     * @param listener told first "loading", then the list or an error
     */
    public void loadStaff(Listener<List<StaffSummary>> listener) {
        listener.onResult(ApiResult.loading());
        api.staff().enqueue(new Callback<List<StaffSummary>>() {
            @Override
            public void onResponse(Call<List<StaffSummary>> call,
                                   Response<List<StaffSummary>> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<List<StaffSummary>> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Assigns a ticket that waits for review to a staff member.
     *
     * @param ticketId the ticket's database id
     * @param staffId the staff member's id
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void assignTicket(long ticketId, long staffId, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        api.assign(ticketId, new AssignRequest(staffId)).enqueue(new Callback<TicketDetail>() {
            @Override
            public void onResponse(Call<TicketDetail> call, Response<TicketDetail> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<TicketDetail> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Rejects a ticket that waits for review.
     *
     * @param ticketId the ticket's database id
     * @param reason why it is rejected; the backend refuses a blank reason
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void rejectTicket(long ticketId, String reason, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        api.reject(ticketId, new RejectRequest(reason)).enqueue(new Callback<TicketDetail>() {
            @Override
            public void onResponse(Call<TicketDetail> call, Response<TicketDetail> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<TicketDetail> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }
}
