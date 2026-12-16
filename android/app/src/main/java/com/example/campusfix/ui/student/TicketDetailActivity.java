package com.example.campusfix.ui.student;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusfix.R;
import com.example.campusfix.data.model.Comment;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.ui.common.ImeInsets;
import com.example.campusfix.ui.common.Initials;
import com.example.campusfix.ui.common.TicketPhoto;
import com.example.campusfix.ui.common.TimelineIcon;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/**
 * Shows one ticket in full: its details, the status timeline and the comments. The reporter
 * of a resolved ticket can confirm and rate it, or reopen it with a reason.
 */
public class TicketDetailActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";

    /** @return an intent that opens the detail screen for this ticket */
    public static Intent newIntent(Context context, long ticketId) {
        return new Intent(context, TicketDetailActivity.class)
                .putExtra(EXTRA_TICKET_ID, ticketId);
    }

    private TicketDetailViewModel viewModel;
    private SessionManager session;
    private long ticketId;

    private View scrollContent;
    private View layoutError;
    private View progressLoading;
    private TextView textErrorMessage;
    private TextView textTicketId;
    private TextView textStatus;
    private StatusLine statusLine;
    private static final int TITLE_PREVIEW_LINES = 3;

    private TextView textTitle;
    private TextView textLocation;
    private TextView textAssignee;
    private TextView textDescription;
    private TextView textNoteLabel;
    private TextView textNote;
    private LinearLayout layoutTimeline;
    private LinearLayout layoutComments;
    private TextView textCommentsEmpty;
    private TextInputLayout inputCommentLayout;
    private TextInputEditText editComment;
    private View buttonSendComment;
    private View buttonConfirm;
    private View buttonReopen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_ticket_detail);

        ImeInsets.apply(findViewById(R.id.main));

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
        statusLine = findViewById(R.id.statusLine);
        textTitle = findViewById(R.id.textTitle);
        // A long title shows three lines; tapping it shows the whole title (D-17).
        textTitle.setOnClickListener(v -> textTitle.setMaxLines(
                textTitle.getMaxLines() == TITLE_PREVIEW_LINES ? Integer.MAX_VALUE
                        : TITLE_PREVIEW_LINES));
        textLocation = findViewById(R.id.textLocation);
        textAssignee = findViewById(R.id.textAssignee);
        textDescription = findViewById(R.id.textDescription);
        textNoteLabel = findViewById(R.id.textNoteLabel);
        textNote = findViewById(R.id.textNote);
        layoutTimeline = findViewById(R.id.layoutTimeline);
        layoutComments = findViewById(R.id.layoutComments);
        textCommentsEmpty = findViewById(R.id.textCommentsEmpty);
        inputCommentLayout = findViewById(R.id.inputCommentLayout);
        editComment = findViewById(R.id.editComment);
        buttonSendComment = findViewById(R.id.buttonSendComment);
        buttonConfirm = findViewById(R.id.buttonConfirm);
        buttonReopen = findViewById(R.id.buttonReopen);

        session = new SessionManager(this);
        viewModel = new ViewModelProvider(this).get(TicketDetailViewModel.class);

        findViewById(R.id.buttonRetry).setOnClickListener(v -> viewModel.load(ticketId));
        buttonSendComment.setOnClickListener(v -> onSendClicked());

        viewModel.getTicket().observe(this, this::render);
        viewModel.getCommentState().observe(this, this::onCommentState);
        viewModel.getConfirmState().observe(this, this::onConfirmState);
        viewModel.getReopenState().observe(this, this::onReopenState);

        if (viewModel.getTicket().getValue() == null) {
            viewModel.load(ticketId);
        }
    }

    private void onSendClicked() {
        String text = editComment.getText() == null
                ? "" : editComment.getText().toString().trim();
        if (text.isEmpty()) {
            inputCommentLayout.setError(getString(R.string.comments_error_empty));
            return;
        }
        inputCommentLayout.setError(null);
        viewModel.postComment(ticketId, text);
    }

    private void onCommentState(ApiResult<Comment> result) {
        if (result == null) {
            return;
        }
        buttonSendComment.setEnabled(!result.isLoading());
        if (result.isSuccess()) {
            editComment.setText("");
            viewModel.clearCommentState();
            viewModel.refresh(ticketId);
        } else if (result.isError()) {
            Snackbar.make(findViewById(R.id.main), result.getMessage(),
                    Snackbar.LENGTH_LONG).show();
            viewModel.clearCommentState();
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

    private void showPhoto(TicketDetail ticket, String kind, int cardId, int imageId) {
        TicketDetail.Attachment photo = ticket.getAttachment(kind);
        findViewById(cardId).setVisibility(photo == null ? View.GONE : View.VISIBLE);
        if (photo != null) {
            TicketPhoto.load(findViewById(imageId), photo.getId());
        }
    }

    private void showTicket(TicketDetail ticket) {
        textTicketId.setText(ticket.getDisplayId());
        textTitle.setText(ticket.getTitle());
        textDescription.setText(ticket.getDescription());
        showPhoto(ticket, "REPORT", R.id.cardReportPhoto, R.id.imageReportPhoto);
        showPhoto(ticket, "RESOLUTION", R.id.cardResolutionPhoto, R.id.imageResolutionPhoto);
        StatusPill.bind(textStatus, ticket.getStatus());
        statusLine.setStatus(ticket.getStatus());

        if (ticket.getLocation() != null) {
            textLocation.setText(getString(R.string.ticket_location_format,
                    ticket.getLocation().getBuilding(),
                    ticket.getLocation().getFloor(),
                    ticket.getLocation().getRoom()));
        } else {
            textLocation.setText("");
        }

        textLocation.setVisibility(ticket.getLocation() != null ? View.VISIBLE : View.GONE);

        if (ticket.getAssignee() != null) {
            textAssignee.setText(getString(R.string.ticket_detail_assignee_format,
                    ticket.getAssignee().getFullName()));
            textAssignee.setVisibility(View.VISIBLE);
        } else {
            textAssignee.setVisibility(View.GONE);
        }

        showNote(ticket);
        AiSuggestionCard.bind(this, ticket.getAiAnalysis());
        showTimeline(ticket);
        showComments(ticket);
        showActionButtons(ticket);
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
        int last = ticket.getTimeline().size() - 1;
        int index = 0;
        for (TicketDetail.TimelineEntry entry : ticket.getTimeline()) {
            View row = inflater.inflate(R.layout.item_timeline_entry, layoutTimeline, false);
            ((ImageView) row.findViewById(R.id.imageTimelineIcon))
                    .setImageResource(TimelineIcon.of(entry.getStatus()));
            ((TextView) row.findViewById(R.id.textTimelineStatus))
                    .setText(StatusPill.label(entry.getStatus()));
            ((TextView) row.findViewById(R.id.textTimelineDate))
                    .setText(formatDate(entry.getChangedAt()));
            row.findViewById(R.id.viewTimelineLine)
                    .setVisibility(index == last ? View.INVISIBLE : View.VISIBLE);
            layoutTimeline.addView(row);
            index++;
        }
    }

    private void showComments(TicketDetail ticket) {
        layoutComments.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Comment comment : ticket.getComments()) {
            View row = inflater.inflate(R.layout.item_comment, layoutComments, false);
            String author = comment.getAuthor() == null ? "" : comment.getAuthor().getFullName();
            ((TextView) row.findViewById(R.id.textCommentAuthor)).setText(author);
            ((TextView) row.findViewById(R.id.textCommentAvatar)).setText(Initials.of(author));
            ((TextView) row.findViewById(R.id.textCommentText)).setText(comment.getText());
            ((TextView) row.findViewById(R.id.textCommentDate))
                    .setText(formatDate(comment.getPostedAt()));
            layoutComments.addView(row);
        }
        textCommentsEmpty.setVisibility(
                ticket.getComments().isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Only the reporter can confirm or reopen, and only while the ticket is RESOLVED. */
    private void showActionButtons(TicketDetail ticket) {
        boolean isReporter = ticket.getReporter() != null
                && ticket.getReporter().getId() == session.getUserId();
        boolean canAct = isReporter && "RESOLVED".equals(ticket.getStatus());
        int visibility = canAct ? View.VISIBLE : View.GONE;
        buttonConfirm.setVisibility(visibility);
        buttonReopen.setVisibility(visibility);
        buttonConfirm.setOnClickListener(v -> showRateDialog());
        buttonReopen.setOnClickListener(v -> showReopenDialog());
    }

    private void showRateDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_rate_ticket, null);
        RatingBar ratingBar = content.findViewById(R.id.ratingBar);
        View error = content.findViewById(R.id.textRatingError);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.rate_dialog_title)
                .setView(content)
                .setPositiveButton(R.string.rate_dialog_submit, null)
                .setNegativeButton(R.string.rate_dialog_cancel, null)
                .create();

        // The click is set here so a missing rating keeps the dialog open.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int rating = Math.round(ratingBar.getRating());
                    if (rating < 1) {
                        error.setVisibility(View.VISIBLE);
                        return;
                    }
                    dialog.dismiss();
                    viewModel.confirm(ticketId, rating);
                }));
        dialog.show();
    }

    private void showReopenDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_reopen_ticket, null);
        TextInputLayout reasonLayout = content.findViewById(R.id.inputReasonLayout);
        TextInputEditText editReason = content.findViewById(R.id.editReason);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reopen_dialog_title)
                .setView(content)
                .setPositiveButton(R.string.reopen_dialog_submit, null)
                .setNegativeButton(R.string.reopen_dialog_cancel, null)
                .create();

        // The click is set here so an empty reason keeps the dialog open.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String reason = editReason.getText() == null
                            ? "" : editReason.getText().toString().trim();
                    if (reason.isEmpty()) {
                        reasonLayout.setError(getString(R.string.reopen_error_empty));
                        return;
                    }
                    dialog.dismiss();
                    viewModel.reopen(ticketId, reason);
                }));
        dialog.show();
    }

    private void onConfirmState(ApiResult<TicketDetail> result) {
        if (result == null) {
            return;
        }
        buttonConfirm.setEnabled(!result.isLoading());
        if (result.isSuccess()) {
            viewModel.clearConfirmState();
            viewModel.refresh(ticketId);
            Snackbar.make(findViewById(R.id.main), R.string.rate_confirmed,
                    Snackbar.LENGTH_LONG).show();
        } else if (result.isError()) {
            Snackbar.make(findViewById(R.id.main), result.getMessage(),
                    Snackbar.LENGTH_LONG).show();
            viewModel.clearConfirmState();
        }
    }

    private void onReopenState(ApiResult<TicketDetail> result) {
        if (result == null) {
            return;
        }
        buttonReopen.setEnabled(!result.isLoading());
        if (result.isSuccess()) {
            viewModel.clearReopenState();
            viewModel.refresh(ticketId);
            Snackbar.make(findViewById(R.id.main), R.string.reopen_done,
                    Snackbar.LENGTH_LONG).show();
        } else if (result.isError()) {
            Snackbar.make(findViewById(R.id.main), result.getMessage(),
                    Snackbar.LENGTH_LONG).show();
            viewModel.clearReopenState();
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