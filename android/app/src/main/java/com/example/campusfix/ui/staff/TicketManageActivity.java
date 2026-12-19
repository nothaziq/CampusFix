package com.example.campusfix.ui.staff;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketDetail;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;
import com.example.campusfix.ui.common.ImeInsets;
import com.example.campusfix.ui.common.PriorityPill;
import com.example.campusfix.ui.common.TicketLabels;
import com.example.campusfix.ui.common.TicketPhoto;
import com.example.campusfix.ui.student.StatusPill;
import com.example.campusfix.util.ImageCompressor;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lets the assigned staff member work on one ticket: start work on an ASSIGNED or REOPENED
 * ticket, and resolve an IN_PROGRESS one with a required note and an optional photo of the
 * finished work. The backend checks that the caller is the assignee and that the move is
 * allowed.
 */
public class TicketManageActivity extends AppCompatActivity {

    private static final String EXTRA_TICKET_ID = "ticket_id";
    private static final long NO_TICKET = -1L;
    private static final String STATUS_ASSIGNED = "ASSIGNED";
    private static final String STATUS_REOPENED = "REOPENED";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATE_PENDING_CAMERA_URI = "pendingCameraUri";
    private static final String STATE_PHOTO_URI = "photoUri";

    private TicketRepository tickets;
    private long ticketId;
    private String status;
    private boolean busy;

    private Button startButton;
    private Button resolveButton;
    private View resolveSection;
    private TextInputLayout noteLayout;
    private TextInputEditText noteInput;
    private ImageView photoPreview;
    private Button cameraButton;
    private Button photoButton;

    /** The compressed copy of the chosen photo; null when no photo is chosen. */
    private File compressedPhoto;
    /** Counts photo choices, so a slow compression of an older choice is ignored. */
    private int photoRequest;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Where the camera is writing right now. Kept so a rotation does not lose it. */
    private Uri pendingCameraUri;
    /**
     * Where the chosen photo came from. Kept so that a rotation, or a switch between light and
     * dark mode, can prepare the same photo again after the screen is rebuilt.
     */
    private Uri photoUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    compressPhoto(uri);
                }
            });

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (saved && pendingCameraUri != null) {
                    compressPhoto(pendingCameraUri);
                }
            });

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
        ImeInsets.apply(content);

        findViewById(R.id.btnBack).setOnClickListener(view -> finish());
        photoPreview = findViewById(R.id.ivResolutionPhoto);
        photoPreview.setVisibility(View.GONE);
        if (savedInstanceState != null) {
            String pending = savedInstanceState.getString(STATE_PENDING_CAMERA_URI);
            if (pending != null) {
                pendingCameraUri = Uri.parse(pending);
            }
        }
        cameraButton = findViewById(R.id.btnTakePhoto);
        cameraButton.setOnClickListener(view -> onCameraClicked());
        photoButton = findViewById(R.id.btnUploadPhoto);
        photoButton.setOnClickListener(view -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));

        startButton = findViewById(R.id.btnStartWork);
        startButton.setOnClickListener(view -> onStartClicked());
        startButton.setEnabled(false);
        resolveSection = findViewById(R.id.resolveSection);
        resolveSection.setVisibility(View.GONE);
        resolveButton = findViewById(R.id.btnResolve);
        resolveButton.setOnClickListener(view -> onResolveClicked());
        noteLayout = findViewById(R.id.noteLayout);
        noteInput = findViewById(R.id.etResolutionNote);

        if (savedInstanceState != null) {
            String photo = savedInstanceState.getString(STATE_PHOTO_URI);
            if (photo != null) {
                compressPhoto(Uri.parse(photo));
            }
        }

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
        String priorityValue = ticket.getPriority();
        if (priorityValue == null && ticket.getAiAnalysis() != null) {
            priorityValue = ticket.getAiAnalysis().getPredictedPriority();
        }
        PriorityPill.bind(findViewById(R.id.chipPriority), priorityValue);
        setText(R.id.tvCategoryReported, TicketLabels.readable(ticket.getCategory()));
        setText(R.id.tvTicketTitle, ticket.getTitle());
        setText(R.id.tvTicketDescription, ticket.getDescription());
        setText(R.id.tvTicketLocation, TicketLabels.location(ticket.getLocation()));
        StatusPill.bind(findViewById(R.id.tvCurrentStatus), status);

        TicketDetail.Attachment reportPhoto = ticket.getAttachment("REPORT");
        boolean hasPhoto = reportPhoto != null;
        ImageView studentPhoto = findViewById(R.id.ivStudentPhoto);
        studentPhoto.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        findViewById(R.id.tvStudentPhotoLabel).setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        if (hasPhoto) {
            TicketPhoto.load(studentPhoto, reportPhoto.getId());
        }

        updateActions();
    }

    /**
     * Start work is offered only for ASSIGNED and REOPENED tickets, and resolving only for
     * IN_PROGRESS ones, the same moves the backend allows.
     */
    void updateActions() {
        boolean canStart = STATUS_ASSIGNED.equalsIgnoreCase(status)
                || STATUS_REOPENED.equalsIgnoreCase(status);
        boolean canResolve = STATUS_IN_PROGRESS.equalsIgnoreCase(status);
        startButton.setVisibility(canStart ? View.VISIBLE : View.GONE);
        startButton.setEnabled(canStart && !busy);
        resolveSection.setVisibility(canResolve ? View.VISIBLE : View.GONE);
        resolveButton.setEnabled(canResolve && !busy);
    }

    private void onResolveClicked() {
        String note = noteInput.getText() == null ? "" : noteInput.getText().toString().trim();
        if (note.isEmpty()) {
            noteLayout.setError(getString(R.string.manage_screen_note_required));
            noteInput.requestFocus();
            return;
        }
        noteLayout.setError(null);
        busy = true;
        resolveButton.setText(R.string.manage_screen_resolving);
        updateActions();
        tickets.resolveTicket(ticketId, note, resolutionPhoto(), result -> {
            if (isFinishing() || isDestroyed() || result.isLoading()) {
                return;
            }
            busy = false;
            resolveButton.setText(R.string.manage_resolve);
            if (result.isSuccess()) {
                noteInput.setText(null);
                clearPhoto();
                photoUri = null;
                showTicket(result.getData());
                showMessage(getString(R.string.manage_screen_new_status,
                        TicketLabels.readable(result.getData().getStatus())));
            } else {
                updateActions();
                showMessage(result.getMessage());
            }
        });
    }

    /** The compressed photo to send with the resolution, or null when none was chosen. */
    File resolutionPhoto() {
        return compressedPhoto;
    }

    /** Shrinks the chosen photo on a background thread, then shows the small copy. */
    private void compressPhoto(Uri uri) {
        photoUri = uri;
        int request = ++photoRequest;
        clearPhoto();
        setPhotoButtonsEnabled(false);
        File folder = new File(getCacheDir(), "images");
        executor.execute(() -> {
            try {
                File small = ImageCompressor.compress(getApplicationContext(), uri, folder);
                runOnUiThread(() -> onPhotoReady(request, small));
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> onPhotoFailed(request));
            }
        });
    }

    private void onPhotoReady(int request, File small) {
        if (request != photoRequest || isDestroyed()) {
            small.delete();
            return;
        }
        setPhotoButtonsEnabled(true);
        compressedPhoto = small;
        photoPreview.setImageURI(Uri.fromFile(small));
        photoPreview.setVisibility(View.VISIBLE);
    }

    private void onPhotoFailed(int request) {
        if (request != photoRequest || isDestroyed()) {
            return;
        }
        photoUri = null;
        setPhotoButtonsEnabled(true);
        showMessage(getString(R.string.manage_screen_photo_failed));
    }

    /** Opens the camera and lets it write the picture into the app's cache folder. */
    private void onCameraClicked() {
        try {
            File folder = new File(getCacheDir(), "images");
            if (!folder.exists() && !folder.mkdirs()) {
                throw new IOException("Cannot create " + folder);
            }
            File file = File.createTempFile("resolution_", ".jpg", folder);
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", file);
            takePhoto.launch(pendingCameraUri);
        } catch (IOException | RuntimeException e) {
            showMessage(getString(R.string.manage_screen_photo_failed));
        }
    }

    /** Switches the camera and gallery buttons together, so one photo is prepared at a time. */
    private void setPhotoButtonsEnabled(boolean enabled) {
        cameraButton.setEnabled(enabled);
        photoButton.setEnabled(enabled);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingCameraUri != null) {
            outState.putString(STATE_PENDING_CAMERA_URI, pendingCameraUri.toString());
        }
        if (photoUri != null) {
            outState.putString(STATE_PHOTO_URI, photoUri.toString());
        }
    }

    /** Forgets the chosen photo and deletes its compressed copy. */
    private void clearPhoto() {
        if (compressedPhoto != null) {
            compressedPhoto.delete();
            compressedPhoto = null;
        }
        photoPreview.setImageDrawable(null);
        photoPreview.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
        if (compressedPhoto != null) {
            compressedPhoto.delete();
        }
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