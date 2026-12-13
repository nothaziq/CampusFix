package com.example.campusfix.ui.student;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.campusfix.R;
import com.example.campusfix.data.draft.ReportDraftStore;
import com.example.campusfix.data.model.NewReport;
import com.example.campusfix.data.model.TicketCreated;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.util.ImageCompressor;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Report an Issue screen. Checks the form, prepares a photo and keeps a draft. */
public class ReportIssueActivity extends AppCompatActivity {

    private static final String STATE_PHOTO_URI = "photoUri";
    private static final String STATE_PENDING_CAMERA_URI = "pendingCameraUri";

    private TextInputLayout inputTitleLayout;
    private TextInputLayout inputDescriptionLayout;
    private TextInputLayout inputBuildingLayout;
    private TextInputLayout inputFloorLayout;
    private TextInputLayout inputRoomLayout;
    private TextInputEditText editTitle;
    private TextInputEditText editDescription;
    private TextInputEditText editBuilding;
    private TextInputEditText editFloor;
    private TextInputEditText editRoom;
    private MaterialAutoCompleteTextView dropdownCategory;
    private ImageView imagePreview;
    private View buttonRemovePhoto;
    private MaterialButton buttonSubmit;

    private ReportViewModel viewModel;
    private ReportDraftStore draftStore;
    /** True once the report is accepted, so onPause does not save the draft again. */
    private boolean reportSent;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** The photo the student chose, or null when there is none. */
    private Uri photoUri;
    /** The small copy of that photo, ready to upload. Null until compression finishes. */
    private File compressedPhoto;
    /** Counts photo choices so an old, slow compression cannot overwrite a newer one. */
    private int photoRequest;
    /** Where the camera is writing right now. Kept so a rotation does not lose it. */
    private Uri pendingCameraUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickFromGallery =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    showPhoto(uri);
                }
            });

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (saved && pendingCameraUri != null) {
                    showPhoto(pendingCameraUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_report_issue);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        inputTitleLayout = findViewById(R.id.inputTitleLayout);
        inputDescriptionLayout = findViewById(R.id.inputDescriptionLayout);
        inputBuildingLayout = findViewById(R.id.inputBuildingLayout);
        inputFloorLayout = findViewById(R.id.inputFloorLayout);
        inputRoomLayout = findViewById(R.id.inputRoomLayout);
        editTitle = findViewById(R.id.editTitle);
        editDescription = findViewById(R.id.editDescription);
        editBuilding = findViewById(R.id.editBuilding);
        editFloor = findViewById(R.id.editFloor);
        editRoom = findViewById(R.id.editRoom);
        dropdownCategory = findViewById(R.id.dropdownCategory);
        imagePreview = findViewById(R.id.imagePreview);
        buttonRemovePhoto = findViewById(R.id.buttonRemovePhoto);
        buttonSubmit = findViewById(R.id.buttonSubmit);

        draftStore = new ReportDraftStore(this, new SessionManager(this).getUserId());

        // Shows a Next key on the multi-line description instead of Enter; the text still wraps.
        editDescription.setRawInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        clearErrorWhenTyping(editTitle, inputTitleLayout);
        clearErrorWhenTyping(editDescription, inputDescriptionLayout);
        clearErrorWhenTyping(editBuilding, inputBuildingLayout);
        clearErrorWhenTyping(editFloor, inputFloorLayout);
        clearErrorWhenTyping(editRoom, inputRoomLayout);

        findViewById(R.id.buttonCamera).setOnClickListener(view -> onCameraClicked());
        findViewById(R.id.buttonGallery).setOnClickListener(view -> pickFromGallery.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        buttonRemovePhoto.setOnClickListener(view -> removePhoto());
        buttonSubmit.setOnClickListener(view -> onSubmitClicked());

        if (savedInstanceState != null) {
            // A rotation: the text fields restore themselves, so only the photo is needed.
            String pending = savedInstanceState.getString(STATE_PENDING_CAMERA_URI);
            if (pending != null) {
                pendingCameraUri = Uri.parse(pending);
            }
            String photo = savedInstanceState.getString(STATE_PHOTO_URI);
            if (photo != null) {
                showPhoto(Uri.parse(photo));
            }
        } else {
            restoreDraft();
            // Start on the title so the student can type straight away.
            editTitle.requestFocus();
        }

        viewModel = new ViewModelProvider(this).get(ReportViewModel.class);
        viewModel.getSubmitState().observe(this, this::onSubmitState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraft();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (photoUri != null) {
            outState.putString(STATE_PHOTO_URI, photoUri.toString());
        }
        if (pendingCameraUri != null) {
            outState.putString(STATE_PENDING_CAMERA_URI, pendingCameraUri.toString());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    /** Writes what the student has typed so far, so leaving the screen loses nothing. */
    private void saveDraft() {
        if (reportSent) {
            return;
        }
        draftStore.save(new ReportDraftStore.Draft(
                textOf(editTitle),
                textOf(editDescription),
                textOf(editBuilding),
                textOf(editFloor),
                textOf(editRoom),
                textOf(dropdownCategory)));
    }

    /** Fills the form from the saved draft, if there is one. */
    private void restoreDraft() {
        ReportDraftStore.Draft draft = draftStore.load();
        if (draft == null) {
            return;
        }
        editTitle.setText(draft.title);
        editDescription.setText(draft.description);
        editBuilding.setText(draft.building);
        editFloor.setText(draft.floor);
        editRoom.setText(draft.room);
        dropdownCategory.setText(draft.category, false);
    }

    private void onCameraClicked() {
        try {
            File folder = new File(getCacheDir(), "images");
            if (!folder.exists() && !folder.mkdirs()) {
                throw new IOException("Cannot create " + folder);
            }
            File file = File.createTempFile("report_", ".jpg", folder);
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", file);
            takePhoto.launch(pendingCameraUri);
        } catch (IOException e) {
            showPhotoError();
        }
    }

    /** Starts shrinking the chosen photo in the background, then shows the small copy. */
    private void showPhoto(Uri uri) {
        photoUri = uri;
        int request = ++photoRequest;
        deleteCompressedPhoto();
        imagePreview.setVisibility(View.GONE);
        buttonRemovePhoto.setVisibility(View.VISIBLE);

        File folder = new File(getCacheDir(), "images");
        executor.execute(() -> {
            try {
                File small = ImageCompressor.compress(getApplicationContext(), uri, folder);
                runOnUiThread(() -> onPhotoCompressed(request, small));
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> onPhotoFailed(request));
            }
        });
    }

    private void onPhotoCompressed(int request, File small) {
        if (request != photoRequest || isDestroyed()) {
            small.delete();
            return;
        }
        compressedPhoto = small;
        imagePreview.setImageURI(Uri.fromFile(small));
        imagePreview.setVisibility(View.VISIBLE);
    }

    private void onPhotoFailed(int request) {
        if (request != photoRequest || isDestroyed()) {
            return;
        }
        removePhoto();
        showPhotoError();
    }

    private void removePhoto() {
        photoRequest++;
        photoUri = null;
        deleteCompressedPhoto();
        imagePreview.setImageDrawable(null);
        imagePreview.setVisibility(View.GONE);
        buttonRemovePhoto.setVisibility(View.GONE);
    }

    private void deleteCompressedPhoto() {
        if (compressedPhoto != null) {
            compressedPhoto.delete();
            compressedPhoto = null;
        }
    }

    private void showPhotoError() {
        Snackbar.make(findViewById(R.id.main), R.string.report_error_photo_failed,
                Snackbar.LENGTH_SHORT).show();
    }

    private void onSubmitClicked() {
        boolean titleOk = showError(inputTitleLayout,
                ReportFormValidator.titleError(textOf(editTitle)));
        boolean descriptionOk = showError(inputDescriptionLayout,
                ReportFormValidator.descriptionError(textOf(editDescription)));
        boolean buildingOk = showError(inputBuildingLayout,
                ReportFormValidator.buildingError(textOf(editBuilding)));
        boolean floorOk = showError(inputFloorLayout,
                ReportFormValidator.floorError(textOf(editFloor)));
        boolean roomOk = showError(inputRoomLayout,
                ReportFormValidator.roomError(textOf(editRoom)));

        if (!titleOk) {
            editTitle.requestFocus();
        } else if (!descriptionOk) {
            editDescription.requestFocus();
        } else if (!buildingOk) {
            editBuilding.requestFocus();
        } else if (!floorOk) {
            editFloor.requestFocus();
        } else if (!roomOk) {
            editRoom.requestFocus();
        } else {
            sendReport();
        }
    }

    private void sendReport() {
        if (photoUri != null && compressedPhoto == null) {
            Snackbar.make(findViewById(R.id.main), R.string.report_submit_photo_wait,
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        String category = ReportCategory.apiValueFor(textOf(dropdownCategory),
                getResources().getStringArray(R.array.report_category_options));
        viewModel.submit(new NewReport(
                textOf(editTitle).trim(),
                textOf(editDescription).trim(),
                textOf(editBuilding).trim(),
                textOf(editFloor).trim(),
                textOf(editRoom).trim(),
                category,
                compressedPhoto));
    }

    private void onSubmitState(ApiResult<TicketCreated> result) {
        boolean sending = result != null && result.isLoading();
        buttonSubmit.setEnabled(!sending);
        buttonSubmit.setText(sending
                ? R.string.report_submit_sending : R.string.report_button_submit);
        if (result == null || sending) {
            return;
        }
        if (result.isError()) {
            Snackbar.make(findViewById(R.id.main), result.getMessage(),
                    Snackbar.LENGTH_LONG).show();
            viewModel.clearSubmitState();
        } else {
            onReportSent(result.getData());
        }
    }

    private void onReportSent(TicketCreated ticket) {
        reportSent = true;
        draftStore.clear();
        deleteCompressedPhoto();
        Toast.makeText(this, getString(R.string.report_submit_sent, ticket.getDisplayId()),
                Toast.LENGTH_SHORT).show();
        startActivity(TicketDetailActivity.newIntent(this, ticket.getId()));
        finish();
    }

    /** Shows the error under the field, or clears it when the id is 0. True when valid. */
    private boolean showError(TextInputLayout layout, @StringRes int error) {
        if (error == 0) {
            layout.setError(null);
            return true;
        }
        layout.setError(getString(error));
        return false;
    }

    private static String textOf(TextView view) {
        return view.getText() == null ? "" : view.getText().toString();
    }

    private static void clearErrorWhenTyping(TextInputEditText edit, TextInputLayout layout) {
        edit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}