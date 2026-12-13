package com.example.campusfix.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Filter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.StaffSummary;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.AdminApiService;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.AdminRepository;
import com.example.campusfix.data.repository.TicketRepository;
import com.example.campusfix.ui.common.TicketLabels;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Lets an admin look at one ticket that waits for review, and assign it to staff or reject it. */
public class ReviewTicketActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";
    private static final String STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    private static final long NO_TICKET = -1L;
    private static final int DATE_LENGTH = 10;

    private TicketRepository tickets;
    private AdminRepository admin;
    private long ticketId;

    private final List<StaffSummary> staffChoices = new ArrayList<>();
    private final List<String> staffLabels = new ArrayList<>();
    private StaffSummary selectedStaff;
    private boolean pendingReview;
    private boolean busy;

    private Button assignButton;
    private Button rejectButton;
    private TextInputEditText reasonInput;
    private TextInputLayout reasonLayout;
    private AutoCompleteTextView staffDropdown;
    private TextInputLayout staffLayout;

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

        // No image library yet, so the photo box stays hidden.
        findViewById(R.id.ivTicketPhoto).setVisibility(View.GONE);

        assignButton = findViewById(R.id.btnAssign);
        staffDropdown = findViewById(R.id.actvStaff);
        staffLayout = findViewById(R.id.staffLayout);
        assignButton.setOnClickListener(view -> onAssignClicked());
        rejectButton = findViewById(R.id.btnReject);
        reasonInput = findViewById(R.id.etRejectReason);
        reasonLayout = findViewById(R.id.reasonLayout);
        rejectButton.setOnClickListener(view -> onRejectClicked());
        staffDropdown.setOnItemClickListener((parent, view, position, id) -> {
            String label = (String) parent.getItemAtPosition(position);
            int index = staffLabels.indexOf(label);
            selectedStaff = index >= 0 ? staffChoices.get(index) : null;
            updateButtons();
        });
        updateButtons();

        String fallback = getString(R.string.review_screen_error_load);
        String network = getString(R.string.review_screen_error_network);
        tickets = new TicketRepository(ApiClient.tickets(this), fallback, network);
        admin = new AdminRepository(
                ApiClient.get(this).create(AdminApiService.class), fallback, network);

        loadTicket();
        loadStaff();
    }

    private void loadTicket() {
        tickets.loadTicket(ticketId, this::onTicketResult);
    }

    private void loadStaff() {
        admin.loadStaff(this::onStaffResult);
    }

    private void onTicketResult(ApiResult<TicketDetail> result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (result.isSuccess()) {
            showTicket(result.getData(), true);
        } else if (result.isError()) {
            Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                            Snackbar.LENGTH_INDEFINITE)
                    .setAction(R.string.review_screen_retry, view -> loadTicket())
                    .show();
        }
    }

    private void onStaffResult(ApiResult<List<StaffSummary>> result) {
        if (isFinishing() || isDestroyed() || result.isLoading()) {
            return;
        }
        if (result.isError()) {
            Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                            Snackbar.LENGTH_INDEFINITE)
                    .setAction(R.string.review_screen_retry, view -> loadStaff())
                    .show();
            return;
        }
        staffChoices.clear();
        staffLabels.clear();
        for (StaffSummary staff : result.getData()) {
            if (staff.isAvailable() && staff.isActive()) {
                staffChoices.add(staff);
                staffLabels.add(getString(R.string.review_screen_staff_label,
                        staff.getFullName(), staff.getDepartment()));
            }
        }
        staffDropdown.setAdapter(new AllItemsAdapter(this, staffLabels));
        staffLayout.setHelperText(staffChoices.isEmpty()
                ? getString(R.string.review_screen_no_staff) : null);
    }

    /**
     * Shows the ticket and enables the actions only while it waits for review.
     *
     * @param ticket the ticket from the server
     * @param warnIfNotPending true to say so when the ticket no longer waits for review
     */
    private void showTicket(TicketDetail ticket, boolean warnIfNotPending) {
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

        pendingReview = STATUS_UNDER_REVIEW.equalsIgnoreCase(ticket.getStatus());
        updateButtons();
        if (!pendingReview && warnIfNotPending) {
            Snackbar.make(findViewById(android.R.id.content),
                    R.string.review_screen_not_pending, Snackbar.LENGTH_LONG).show();
        }
    }

    /**
     * Shows the ticket the server returned after an action, so the admin sees its new status
     * (for example Assigned or Rejected). The actions stay disabled because the ticket no
     * longer waits for review; the queue on the home screen reloads when the admin goes back.
     */
    private void showActionResult(TicketDetail updated, String message) {
        showTicket(updated, false);
        reasonInput.setText(null);
        reasonInput.setEnabled(false);
        staffDropdown.setEnabled(false);
        Snackbar.make(findViewById(android.R.id.content),
                getString(R.string.review_screen_new_status, message,
                        TicketLabels.readable(updated.getStatus())),
                Snackbar.LENGTH_LONG).show();
    }

    private void onAssignClicked() {
        if (selectedStaff == null) {
            Snackbar.make(findViewById(android.R.id.content),
                    R.string.review_screen_pick_staff, Snackbar.LENGTH_SHORT).show();
            return;
        }
        StaffSummary chosen = selectedStaff;
        busy = true;
        assignButton.setText(R.string.review_screen_assigning);
        updateButtons();
        admin.assignTicket(ticketId, chosen.getId(), result -> {
            if (isFinishing() || isDestroyed() || result.isLoading()) {
                return;
            }
            busy = false;
            assignButton.setText(R.string.review_assign);
            updateButtons();
            if (result.isSuccess()) {
                showActionResult(result.getData(),
                        getString(R.string.review_screen_assigned, chosen.getFullName()));
            } else {
                Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void onRejectClicked() {
        String reason = reasonInput.getText() == null ? "" : reasonInput.getText().toString().trim();
        if (reason.isEmpty()) {
            reasonLayout.setError(getString(R.string.review_screen_reason_required));
            reasonInput.requestFocus();
            return;
        }
        reasonLayout.setError(null);
        busy = true;
        rejectButton.setText(R.string.review_screen_rejecting);
        updateButtons();
        admin.rejectTicket(ticketId, reason, result -> {
            if (isFinishing() || isDestroyed() || result.isLoading()) {
                return;
            }
            busy = false;
            rejectButton.setText(R.string.review_reject);
            updateButtons();
            if (result.isSuccess()) {
                showActionResult(result.getData(), getString(R.string.review_screen_rejected));
            } else {
                Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void updateButtons() {
        assignButton.setEnabled(pendingReview && selectedStaff != null && !busy);
        rejectButton.setEnabled(pendingReview && !busy);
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

    /** A dropdown list that always shows every staff member, even after one is picked. */
    private static class AllItemsAdapter extends ArrayAdapter<String> {
        private final List<String> items;

        AllItemsAdapter(Context context, List<String> items) {
            super(context, android.R.layout.simple_list_item_1, items);
            this.items = items;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults results = new FilterResults();
                    results.values = items;
                    results.count = items.size();
                    return results;
                }

                @Override
                protected void publishResults(CharSequence constraint, FilterResults results) {
                    notifyDataSetChanged();
                }
            };
        }
    }
}