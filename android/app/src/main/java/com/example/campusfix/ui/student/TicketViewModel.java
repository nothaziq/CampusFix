package com.example.campusfix.ui.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusfix.R;
import com.example.campusfix.data.local.TicketCache;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;
import com.example.campusfix.data.session.SessionManager;

import java.util.List;

/**
 * Holds the ticket list for a screen. It survives rotation, so the list is not reloaded
 * every time the phone turns. Every full list from the server is also saved on the phone.
 */
public class TicketViewModel extends AndroidViewModel {

    private final TicketRepository repository;
    private final TicketCache cache;
    private final SessionManager session;
    private final MutableLiveData<ApiResult<List<TicketSummary>>> tickets =
            new MutableLiveData<>();

    public TicketViewModel(@NonNull Application application) {
        super(application);
        repository = new TicketRepository(
                ApiClient.tickets(application),
                application.getString(R.string.ticket_load_error_generic),
                application.getString(R.string.ticket_load_error_network));
        cache = TicketCache.create(application);
        session = new SessionManager(application);
    }

    /** @return the state of the ticket list: loading, the tickets, or an error */
    public LiveData<ApiResult<List<TicketSummary>>> getTickets() {
        return tickets;
    }

    /**
     * Loads the list again from the backend.
     *
     * @param status only tickets in this status, for example "ASSIGNED"; null for all
     */
    public void loadTickets(String status) {
        repository.loadTickets(status, result -> {
            // Only the full list is saved, never a filtered one.
            if (status == null && result.isSuccess() && result.getData() != null) {
                cache.save(session.getUserId(), result.getData());
            }
            tickets.setValue(result);
        });
    }
}