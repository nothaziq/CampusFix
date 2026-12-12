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
 * every time the phone turns. The saved copy is shown while the server answers, and every
 * full list from the server is saved for next time.
 */
public class TicketViewModel extends AndroidViewModel {

    private final TicketRepository repository;
    private final TicketCache cache;
    private final SessionManager session;
    private final MutableLiveData<ApiResult<List<TicketSummary>>> tickets =
            new MutableLiveData<>();

    /** True while the screen shows the saved copy because the server has not answered. */
    private boolean showingSavedCopy;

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
        long ownerId = session.getUserId();

        if (status == null) {
            cache.load(ownerId, saved -> {
                ApiResult<List<TicketSummary>> current = tickets.getValue();
                boolean serverHasNotAnswered = current == null || current.isLoading();
                if (!saved.isEmpty() && serverHasNotAnswered) {
                    showingSavedCopy = true;
                    tickets.setValue(ApiResult.success(saved));
                }
            });
        }

        repository.loadTickets(status, result -> {
            if (result.isLoading() && showingSavedCopy) {
                return; // keep the saved list on screen instead of a spinner
            }
            if (result.isError() && showingSavedCopy) {
                return; // offline: keep the saved list instead of an error screen
            }
            if (result.isSuccess()) {
                showingSavedCopy = false;
                // Only the full list is saved, never a filtered one.
                if (status == null && result.getData() != null) {
                    cache.save(ownerId, result.getData());
                }
            }
            tickets.setValue(result);
        });
    }
}