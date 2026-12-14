package com.example.campusfix.ui.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusfix.R;
import com.example.campusfix.data.model.Comment;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;

/** Holds one ticket's detail for the detail screen, so rotation does not reload it. */
public class TicketDetailViewModel extends AndroidViewModel {

    /** Loads the ticket; its errors talk about loading. */
    private final TicketRepository repository;
    /** Sends comments; its errors talk about the comment (defect D-06). */
    private final TicketRepository commentRepository;
    /** Confirms and reopens; its errors talk about updating the ticket. */
    private final TicketRepository updateRepository;
    private final MutableLiveData<ApiResult<TicketDetail>> ticket = new MutableLiveData<>();
    private final MutableLiveData<ApiResult<Comment>> commentState = new MutableLiveData<>();
    private final MutableLiveData<ApiResult<TicketDetail>> confirmState =
            new MutableLiveData<>();
    private final MutableLiveData<ApiResult<TicketDetail>> reopenState =
            new MutableLiveData<>();

    public TicketDetailViewModel(@NonNull Application application) {
        super(application);
        String network = application.getString(R.string.ticket_load_error_network);
        repository = new TicketRepository(ApiClient.tickets(application),
                application.getString(R.string.ticket_load_error_generic), network);
        commentRepository = new TicketRepository(ApiClient.tickets(application),
                application.getString(R.string.comment_send_error_generic), network);
        updateRepository = new TicketRepository(ApiClient.tickets(application),
                application.getString(R.string.ticket_update_error_generic), network);
    }

    /** @return the state of the ticket: loading, the detail, or an error */
    public LiveData<ApiResult<TicketDetail>> getTicket() {
        return ticket;
    }

    /** @return the state of the last comment being sent; null when nothing is pending */
    public LiveData<ApiResult<Comment>> getCommentState() {
        return commentState;
    }

    /** @return the state of the last confirm request; null when nothing is pending */
    public LiveData<ApiResult<TicketDetail>> getConfirmState() {
        return confirmState;
    }

    /** @return the state of the last reopen request; null when nothing is pending */
    public LiveData<ApiResult<TicketDetail>> getReopenState() {
        return reopenState;
    }

    /** Loads the ticket from the backend. */
    public void load(long id) {
        repository.loadTicket(id, ticket::setValue);
    }

    /** Reloads the ticket without showing the loading spinner, so the screen does not flash. */
    public void refresh(long id) {
        repository.loadTicket(id, result -> {
            if (!result.isLoading()) {
                ticket.setValue(result);
            }
        });
    }

    /** Sends a comment. The screen reacts to {@link #getCommentState()}. */
    public void postComment(long id, String text) {
        commentRepository.postComment(id, text, commentState::setValue);
    }

    /** Call after the screen has handled a finished comment, so it is not handled twice. */
    public void clearCommentState() {
        commentState.setValue(null);
    }

    /** Confirms the ticket with a rating. The screen reacts to {@link #getConfirmState()}. */
    public void confirm(long id, int rating) {
        updateRepository.confirmTicket(id, rating, confirmState::setValue);
    }

    /** Call after the screen has handled a finished confirm, so it is not handled twice. */
    public void clearConfirmState() {
        confirmState.setValue(null);
    }

    /** Reopens the ticket with a reason. The screen reacts to {@link #getReopenState()}. */
    public void reopen(long id, String reason) {
        updateRepository.reopenTicket(id, reason, reopenState::setValue);
    }

    /** Call after the screen has handled a finished reopen, so it is not handled twice. */
    public void clearReopenState() {
        reopenState.setValue(null);
    }
}