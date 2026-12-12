package com.example.campusfix.ui.student;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.campusfix.R;
import com.example.campusfix.data.model.NewReport;
import com.example.campusfix.data.model.TicketCreated;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;

/** Sends a report and keeps its state, so a rotation does not send it twice. */
public class ReportViewModel extends AndroidViewModel {

    private final TicketRepository repository;
    private final MutableLiveData<ApiResult<TicketCreated>> submitState = new MutableLiveData<>();

    public ReportViewModel(@NonNull Application application) {
        super(application);
        repository = new TicketRepository(
                ApiClient.tickets(application),
                application.getString(R.string.report_submit_failed),
                application.getString(R.string.ticket_load_error_network));
    }

    /** @return the state of the report being sent; null when nothing is pending */
    public LiveData<ApiResult<TicketCreated>> getSubmitState() {
        return submitState;
    }

    /** Sends the report, unless one is already on its way. */
    public void submit(NewReport report) {
        ApiResult<TicketCreated> current = submitState.getValue();
        if (current != null && current.isLoading()) {
            return;
        }
        repository.submitReport(report, submitState::setValue);
    }

    /** Call after the screen has handled a failure, so it is not shown twice. */
    public void clearSubmitState() {
        submitState.setValue(null);
    }
}