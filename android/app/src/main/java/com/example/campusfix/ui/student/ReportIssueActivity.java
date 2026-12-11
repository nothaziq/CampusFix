package com.example.campusfix.ui.student;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;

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

import com.example.campusfix.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;

/** Report an Issue screen. Checks the form and picks a photo; sending comes in a later commit. */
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
    private ImageView imagePreview;
    private View buttonRemovePhoto;

    /** The photo the student chose, or null when there is none. */
    private Uri photoUri;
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
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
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
        imagePreview = findViewById(R.id.imagePreview);
        buttonRemovePhoto = findViewById(R.id.buttonRemovePhoto);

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
        findViewById(R.id.buttonSubmit).setOnClickListener(view -> onSubmitClicked());

        if (savedInstanceState != null) {
            String pending = savedInstanceState.getString(STATE_PENDING_CAMERA_URI);
            if (pending != null) {
                pendingCameraUri = Uri.parse(pending);
            }
            String photo = savedInstanceState.getString(STATE_PHOTO_URI);
            if (photo != null) {
                showPhoto(Uri.parse(photo));
            }
        }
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
            Snackbar.make(findViewById(R.id.main), R.string.report_error_photo_failed,
                    Snackbar.LENGTH_SHORT).show();
        }
    }

    private void showPhoto(Uri uri) {
        photoUri = uri;
        imagePreview.setImageURI(uri);
        imagePreview.setVisibility(View.VISIBLE);
        buttonRemovePhoto.setVisibility(View.VISIBLE);
    }

    private void removePhoto() {
        photoUri = null;
        imagePreview.setImageDrawable(null);
        imagePreview.setVisibility(View.GONE);
        buttonRemovePhoto.setVisibility(View.GONE);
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
            Snackbar.make(findViewById(R.id.main), R.string.report_submit_pending,
                    Snackbar.LENGTH_SHORT).show();
        }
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

    private static String textOf(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString();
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