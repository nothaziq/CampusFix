package com.example.campusfix.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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

/** Lets an admin look at one ticket that waits for review, with the AI's suggestion. */
public class ReviewTicketActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";
    private static final long NO_TICKET = -1L;
    private static final int DATE_LENGTH = 10;

    private TicketRepository repository;
    private long ticketId;

    /**
     * Opens the review screen for one ticket.
     *
     * @param context the screen that opens it
     * @param ticketId the ticket's database id
     */
    public static void start(Context context, long ticketId) {
        Intent intent = new Intent(context, ReviewTicketActivity.class);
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
        setContentView(R.layout.activity_review_ticket);

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(view -> finish());

        // No image library yet, so the photo box stays hidden. Assign and reject come next.
        findViewById(R.id.ivTicketPhoto).setVisibility(View.GONE);
        findViewById(R.id.btnAssign).setEnabled(false);
        findViewById(R.id.btnReject).setEnabled(false);

        repository = new TicketRepository(ApiClient.tickets(this),
                getString(R.string.review_screen_error_load),
                getString(R.string.review_screen_error_network));
        loadTicket();
    }

    private void loadTicket() {
        repository.loadTicket(ticketId, this::onTicketResult);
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
                    .setAction(R.string.review_screen_retry, view -> loadTicket())
                    .show();
        }
    }

    private void showTicket(TicketDetail ticket) {
        setText(R.id.tvTicketId, ticket.getDisplayId());
        Chip status = findViewById(R.id.chipStatus);
        status.setText(TicketLabels.readable(ticket.getStatus()));

        String reporter = ticket.getReporter() == null ? "" : ticket.getReporter().getFullName();
        setText(R.id.tvSubmittedBy, getString(R.string.review_screen_submitted_by,
                reporter == null ? "" : reporter, dateOf(ticket.getCreatedAt())));
        setText(R.id.tvTicketTitle, ticket.getTitle());
        setText(R.id.tvTicketDescription, ticket.getDescription());
        setText(R.id.tvTicketLocation, TicketLabels.location(ticket.getLocation()));

        showAiSuggestion(ticket.getAiAnalysis());
    }

    private void showAiSuggestion(TicketDetail.AiAnalysis analysis) {
        if (analysis == null) {
            String none = getString(R.string.review_value_placeholder);
            setText(R.id.tvAiCategory, none);
            setText(R.id.tvAiPriority, none);
            setText(R.id.tvAiConfidence, none);
            setText(R.id.tvAiSummary, getString(R.string.review_ai_none));
            return;
        }
        setText(R.id.tvAiCategory, TicketLabels.readable(analysis.getPredictedCategory()));
        setText(R.id.tvAiPriority, TicketLabels.readable(analysis.getPredictedPriority()));
        int percent = (int) Math.round(analysis.getConfidence() * 100);
        setText(R.id.tvAiConfidence, getString(R.string.review_screen_confidence, percent));
        String summary = analysis.getSummary();
        setText(R.id.tvAiSummary, summary == null || summary.trim().isEmpty()
                ? getString(R.string.review_ai_none) : summary);
    }

    /** Keeps only the date part of a time like 2026-12-01T08:45:00. */
    private String dateOf(String time) {
        if (time == null) {
            return "";
        }
        return time.length() >= DATE_LENGTH ? time.substring(0, DATE_LENGTH) : time;
    }

    private void setText(int viewId, String text) {
        TextView view = findViewById(viewId);
        view.setText(text == null ? "" : text);
    }
}