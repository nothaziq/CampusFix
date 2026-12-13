package com.example.campusfix.data.repository;

import com.example.campusfix.data.model.Comment;
import com.example.campusfix.data.model.CommentRequest;
import com.example.campusfix.data.model.ConfirmRequest;
import com.example.campusfix.data.model.NewReport;
import com.example.campusfix.data.model.ReopenRequest;
import com.example.campusfix.data.model.TicketCreated;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.ApiResults;
import com.example.campusfix.data.network.TicketApiService;

import java.io.File;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Loads tickets from the backend and reports progress as ApiResult values. */
public class TicketRepository {

    /** Receives each state of a request: first loading, then success or error. */
    public interface Listener<T> {
        void onResult(ApiResult<T> result);
    }

    private final TicketApiService api;
    private final String fallbackMessage;
    private final String networkMessage;

    /**
     * @param api the ticket endpoints
     * @param fallbackMessage shown when the server's own message cannot be read
     * @param networkMessage shown when the server cannot be reached
     */
    public TicketRepository(TicketApiService api, String fallbackMessage,
                            String networkMessage) {
        this.api = api;
        this.fallbackMessage = fallbackMessage;
        this.networkMessage = networkMessage;
    }

    /**
     * Loads the tickets the signed-in user may see.
     *
     * @param status only tickets in this status; null for all
     * @param listener told first "loading", then the outcome
     */
    public void loadTickets(String status, Listener<List<TicketSummary>> listener) {
        listener.onResult(ApiResult.loading());
        api.list(status).enqueue(new Callback<List<TicketSummary>>() {
            @Override
            public void onResponse(Call<List<TicketSummary>> call,
                                   Response<List<TicketSummary>> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<List<TicketSummary>> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Sends a new report, with its photo when there is one.
     *
     * @param report what the student filled in
     * @param listener told first "loading", then the new ticket or an error
     */
    public void submitReport(NewReport report, Listener<TicketCreated> listener) {
        listener.onResult(ApiResult.loading());
        MultipartBody.Part image = null;
        if (report.photo != null) {
            image = MultipartBody.Part.createFormData("image", report.photo.getName(),
                    RequestBody.create(report.photo, MediaType.parse("image/jpeg")));
        }
        api.create(text(report.title), text(report.description), text(report.building),
                        text(report.floor), text(report.room), text(report.category), image)
                .enqueue(new Callback<TicketCreated>() {
                    @Override
                    public void onResponse(Call<TicketCreated> call,
                                           Response<TicketCreated> response) {
                        listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
                    }

                    @Override
                    public void onFailure(Call<TicketCreated> call, Throwable t) {
                        listener.onResult(ApiResults.fromFailure(networkMessage));
                    }
                });
    }

    private static RequestBody text(String value) {
        return RequestBody.create(value, MediaType.parse("text/plain; charset=utf-8"));
    }

    /**
     * Loads one ticket with its full detail.
     *
     * @param id the ticket's database id
     * @param listener told first "loading", then the outcome
     */
    public void loadTicket(long id, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        api.get(id).enqueue(new Callback<TicketDetail>() {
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
     * Adds a comment to a ticket.
     *
     * @param id the ticket's database id
     * @param text what the user wrote
     * @param listener told first "loading", then the saved comment or an error
     */
    public void postComment(long id, String text, Listener<Comment> listener) {
        listener.onResult(ApiResult.loading());
        api.addComment(id, new CommentRequest(text)).enqueue(new Callback<Comment>() {
            @Override
            public void onResponse(Call<Comment> call, Response<Comment> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<Comment> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Confirms a resolved ticket and rates the work.
     *
     * @param id the ticket's database id
     * @param rating from 1 to 5
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void confirmTicket(long id, int rating, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        api.confirm(id, new ConfirmRequest(rating)).enqueue(new Callback<TicketDetail>() {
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
     * Reopens a resolved ticket because the problem is not fixed.
     *
     * @param id the ticket's database id
     * @param reason what is still wrong
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void reopenTicket(long id, String reason, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        api.reopen(id, new ReopenRequest(reason)).enqueue(new Callback<TicketDetail>() {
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
     * The assigned staff member starts work on an ASSIGNED or REOPENED ticket.
     *
     * @param id the ticket's database id
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void startTicket(long id, Listener<TicketDetail> listener) {
        enqueueDetail(api.start(id), listener);
    }

    /**
     * The assigned staff member resolves an IN_PROGRESS ticket.
     *
     * @param id the ticket's database id
     * @param note what was done; the backend refuses a blank note
     * @param photo an optional photo of the finished work, already compressed; may be null
     * @param listener told first "loading", then the updated ticket or an error
     */
    public void resolveTicket(long id, String note, File photo,
                              Listener<TicketDetail> listener) {
        MultipartBody.Part image = null;
        if (photo != null) {
            image = MultipartBody.Part.createFormData("image", photo.getName(),
                    RequestBody.create(photo, MediaType.parse("image/jpeg")));
        }
        enqueueDetail(api.resolve(id, text(note), image), listener);
    }

    /** Runs a call that answers with the full ticket and reports it to the listener. */
    private void enqueueDetail(Call<TicketDetail> call, Listener<TicketDetail> listener) {
        listener.onResult(ApiResult.loading());
        call.enqueue(new Callback<TicketDetail>() {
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
