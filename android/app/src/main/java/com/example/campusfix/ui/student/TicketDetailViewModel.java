package com.example.campusfix.ui.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;

/** Holds one ticket's detail for the detail screen, so rotation does not reload it. */
public class TicketDetailViewModel extends AndroidViewModel {

    private final TicketRepository repository;
    private final MutableLiveData<ApiResult<TicketDetail>> ticket = new MutableLiveData<>();

    public TicketDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new TicketRepository(
                ApiClient.tickets(application),
                application.getString(R.string.ticket_load_error_generic),
                application.getString(R.string.ticket_load_error_network));
    }

    /** @return the state of the ticket: loading, the detail, or an error */
    public LiveData<ApiResult<TicketDetail>> getTicket() {
        return ticket;
    }

    /** Loads the ticket from the backend. */
    public void load(long id) {
        repository.loadTicket(id, ticket::setValue);
    }
}