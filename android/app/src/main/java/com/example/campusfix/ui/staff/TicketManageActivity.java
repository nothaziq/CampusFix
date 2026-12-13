package com.example.campusfix.ui.staff;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;
import com.example.campusfix.ui.common.TicketLabels;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

/**
 * Lets the assigned staff member work on one ticket: start work on an ASSIGNED or REOPENED
 * ticket. The backend checks that the caller is the assignee and that the move is allowed.
 */
public class TicketManageActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";
    private static final long NO_TICKET = -1L;
    private static final String STATUS_ASSIGNED = "ASSIGNED";
    private static final String STATUS_REOPENED = "REOPENED";

    private TicketRepository tickets;
    private long ticketId;
    private String status;
    private boolean busy;

    private Button startButton;

    /**
     * Opens the manage screen for one ticket.
     *
     * @param context the screen that opens it
     * @param ticketId the ticket's database id
     */
    public static void start(Context context, long ticketId) {
        Intent intent = new Intent(context, TicketManageActivity.class);
        intent.putExtra(EXTRA_TICKET_ID, ticketId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ticketId = getIntent().getLongExtra(EXTRA_TICKET_ID, NO_TICKET);
        if (ticketId == NO_TICKET) {
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_ticket_manage);
        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(view -> finish());
        // No image library yet, so the student's photo box stays hidden.
        findViewById(R.id.ivStudentPhoto).setVisibility(View.GONE);
        findViewById(R.id.resolveSection).setVisibility(View.GONE);

        startButton = findViewById(R.id.btnStartWork);
        startButton.setOnClickListener(view -> onStartClicked());
        startButton.setEnabled(false);

        tickets = new TicketRepository(ApiClient.tickets(this),
                getString(R.string.manage_screen_error_load),
                getString(R.string.manage_screen_error_network));
        loadTicket();
    }

    private void loadTicket() {
        tickets.loadTicket(ticketId, this::onTicketResult);
    }

    private void onTicketResult(ApiResult<TicketDetail> result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (result.isSuccess()) {
            showTicket(result.getData());
        } else if (result.isError()) {
            Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                            Snackbar.LENGTH_INDEFINITE)
                    .setAction(R.string.manage_screen_retry, view -> loadTicket())
                    .show();
        }
    }

    /** Fills the screen and shows only the action the ticket's status allows. */
    void showTicket(TicketDetail ticket) {
        status = ticket.getStatus();
        setText(R.id.tvTicketId, ticket.getDisplayId());
        Chip priority = findViewById(R.id.chipPriority);
        priority.setText(TicketLabels.readable(ticket.getPriority()));
        setText(R.id.tvCategoryReported, TicketLabels.readable(ticket.getCategory()));
        setText(R.id.tvTicketTitle, ticket.getTitle());
        setText(R.id.tvTicketDescription, ticket.getDescription());
        setText(R.id.tvTicketLocation, TicketLabels.location(ticket.getLocation()));
        setText(R.id.tvCurrentStatus, TicketLabels.readable(status));
        updateActions();
    }

    /** Start work is offered only for ASSIGNED and REOPENED tickets. */
    void updateActions() {
        boolean canStart = STATUS_ASSIGNED.equalsIgnoreCase(status)
                || STATUS_REOPENED.equalsIgnoreCase(status);
        startButton.setVisibility(canStart ? View.VISIBLE : View.GONE);
        startButton.setEnabled(canStart && !busy);
    }

    private void onStartClicked() {
        busy = true;
        startButton.setText(R.string.manage_screen_starting);
        updateActions();
        tickets.startTicket(ticketId, result -> {
            if (isFinishing() || isDestroyed() || result.isLoading()) {
                return;
            }
            busy = false;
            startButton.setText(R.string.manage_start_work);
            if (result.isSuccess()) {
                showTicket(result.getData());
                showMessage(getString(R.string.manage_screen_new_status,
                        TicketLabels.readable(result.getData().getStatus())));
            } else {
                updateActions();
                showMessage(result.getMessage());
            }
        });
    }

    void showMessage(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }

    private void setText(int viewId, String text) {
        TextView view = findViewById(viewId);
        view.setText(text == null ? "" : text);
    }
}
