package com.example.campusfix.ui.student;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiResult;
import com.google.android.material.appbar.MaterialToolbar;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/** Shows one ticket in full: its details and the timeline of status changes. */
public class TicketDetailActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";

    /** @return an intent that opens the detail screen for this ticket */
    public static Intent newIntent(Context context, long ticketId) {
        return new Intent(context, TicketDetailActivity.class)
                .putExtra(EXTRA_TICKET_ID, ticketId);
    }

    private TicketDetailViewModel viewModel;
    private long ticketId;

    private View scrollContent;
    private View layoutError;
    private View progressLoading;
    private TextView textErrorMessage;
    private TextView textTicketId;
    private TextView textStatus;
    private TextView textTitle;
    private TextView textLocation;
    private TextView textAssignee;
    private TextView textDescription;
    private TextView textNoteLabel;
    private TextView textNote;
    private android.widget.LinearLayout layoutTimeline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_ticket_detail);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        ticketId = getIntent().getLongExtra(EXTRA_TICKET_ID, -1);
        if (ticketId < 0) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        scrollContent = findViewById(R.id.scrollContent);
        layoutError = findViewById(R.id.layoutError);
        progressLoading = findViewById(R.id.progressLoading);
        textErrorMessage = findViewById(R.id.textErrorMessage);
        textTicketId = findViewById(R.id.textTicketId);
        textStatus = findViewById(R.id.textStatus);
        textTitle = findViewById(R.id.textTitle);
        textLocation = findViewById(R.id.textLocation);
        textAssignee = findViewById(R.id.textAssignee);
        textDescription = findViewById(R.id.textDescription);
        textNoteLabel = findViewById(R.id.textNoteLabel);
        textNote = findViewById(R.id.textNote);
        layoutTimeline = findViewById(R.id.layoutTimeline);

        findViewById(R.id.buttonRetry).setOnClickListener(v -> viewModel.load(ticketId));

        viewModel = new ViewModelProvider(this).get(TicketDetailViewModel.class);
        viewModel.getTicket().observe(this, this::render);

        if (viewModel.getTicket().getValue() == null) {
            viewModel.load(ticketId);
        }
    }

    private void render(ApiResult<TicketDetail> result) {
        progressLoading.setVisibility(result.isLoading() ? View.VISIBLE : View.GONE);
        layoutError.setVisibility(result.isError() ? View.VISIBLE : View.GONE);
        scrollContent.setVisibility(result.isSuccess() ? View.VISIBLE : View.GONE);

        if (result.isError()) {
            textErrorMessage.setText(result.getMessage());
        } else if (result.isSuccess()) {
            showTicket(result.getData());
        }
    }

    private void showTicket(TicketDetail ticket) {
        textTicketId.setText(ticket.getDisplayId());
        textTitle.setText(ticket.getTitle());
        textDescription.setText(ticket.getDescription());
        StatusPill.bind(textStatus, ticket.getStatus());

        if (ticket.getLocation() != null) {
            textLocation.setText(getString(R.string.ticket_location_format,
                    ticket.getLocation().getBuilding(),
                    ticket.getLocation().getFloor(),
                    ticket.getLocation().getRoom()));
        } else {
            textLocation.setText("");
        }

        if (ticket.getAssignee() != null) {
            textAssignee.setText(getString(R.string.ticket_detail_assignee_format,
                    ticket.getAssignee().getFullName()));
            textAssignee.setVisibility(View.VISIBLE);
        } else {
            textAssignee.setVisibility(View.GONE);
        }

        showNote(ticket);
        showTimeline(ticket);
    }

    /** Shows the resolution note or the rejection reason, when the ticket has one. */
    private void showNote(TicketDetail ticket) {
        String note = null;
        int label = 0;
        if (ticket.getRejectionReason() != null && !ticket.getRejectionReason().isEmpty()) {
            note = ticket.getRejectionReason();
            label = R.string.ticket_detail_rejection_label;
        } else if (ticket.getResolutionNote() != null && !ticket.getResolutionNote().isEmpty()) {
            note = ticket.getResolutionNote();
            label = R.string.ticket_detail_resolution_label;
        }

        int visibility = note == null ? View.GONE : View.VISIBLE;
        textNoteLabel.setVisibility(visibility);
        textNote.setVisibility(visibility);
        if (note != null) {
            textNoteLabel.setText(label);
            textNote.setText(note);
        }
    }

    private void showTimeline(TicketDetail ticket) {
        layoutTimeline.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (TicketDetail.TimelineEntry entry : ticket.getTimeline()) {
            View row = inflater.inflate(R.layout.item_timeline_entry, layoutTimeline, false);
            ((TextView) row.findViewById(R.id.textTimelineStatus))
                    .setText(StatusPill.label(entry.getStatus()));
            ((TextView) row.findViewById(R.id.textTimelineDate))
                    .setText(formatDate(entry.getChangedAt()));
            layoutTimeline.addView(row);
        }
    }

    /** Turns a server timestamp such as 2026-12-12T09:30:00Z into a readable local date. */
    @NonNull
    private String formatDate(String iso) {
        if (iso == null) {
            return "";
        }
        try {
            return OffsetDateTime.parse(iso)
                    .atZoneSameInstant(java.time.ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM,
                            FormatStyle.SHORT));
        } catch (RuntimeException e) {
            return iso;
        }
    }
}