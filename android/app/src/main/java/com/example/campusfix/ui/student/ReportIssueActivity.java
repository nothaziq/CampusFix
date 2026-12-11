package com.example.campusfix.ui.student;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Report an Issue screen. Checks the form; sending the report comes in a later commit. */
public class ReportIssueActivity extends AppCompatActivity {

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

        clearErrorWhenTyping(editTitle, inputTitleLayout);
        clearErrorWhenTyping(editDescription, inputDescriptionLayout);
        clearErrorWhenTyping(editBuilding, inputBuildingLayout);
        clearErrorWhenTyping(editFloor, inputFloorLayout);
        clearErrorWhenTyping(editRoom, inputRoomLayout);

        findViewById(R.id.buttonSubmit).setOnClickListener(view -> onSubmitClicked());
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