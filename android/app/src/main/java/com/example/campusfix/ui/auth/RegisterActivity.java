package com.example.campusfix.ui.auth;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Registration screen for new students. Checks the input before anything is sent. */
public class RegisterActivity extends AppCompatActivity {

    private static final int NO_ERROR = 0;

    private TextInputLayout layoutFullName;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutStudentId;
    private TextInputLayout layoutPassword;
    private TextInputLayout layoutConfirmPassword;
    private TextInputEditText editFullName;
    private TextInputEditText editEmail;
    private TextInputEditText editStudentId;
    private TextInputEditText editPassword;
    private TextInputEditText editConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        layoutFullName = findViewById(R.id.layoutFullName);
        layoutEmail = findViewById(R.id.layoutEmail);
        layoutStudentId = findViewById(R.id.layoutStudentId);
        layoutPassword = findViewById(R.id.layoutPassword);
        layoutConfirmPassword = findViewById(R.id.layoutConfirmPassword);
        editFullName = findViewById(R.id.editFullName);
        editEmail = findViewById(R.id.editEmail);
        editStudentId = findViewById(R.id.editStudentId);
        editPassword = findViewById(R.id.editPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);

        findViewById(R.id.buttonRegister).setOnClickListener(view -> onRegisterClicked());
        findViewById(R.id.buttonBackToLogin).setOnClickListener(view -> finish());
        editConfirmPassword.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                onRegisterClicked();
                return true;
            }
            return false;
        });
    }

    private void onRegisterClicked() {
        String fullName = textOf(editFullName).trim();
        String email = textOf(editEmail).trim();
        String studentId = textOf(editStudentId).trim();
        String password = textOf(editPassword);
        String confirm = textOf(editConfirmPassword);

        boolean allOk = true;
        allOk &= showError(layoutFullName, AuthValidator.isBlank(fullName)
                ? R.string.register_error_full_name : NO_ERROR);
        allOk &= showError(layoutEmail, emailMessage(AuthValidator.checkRegisterEmail(email)));
        allOk &= showError(layoutStudentId, AuthValidator.isBlank(studentId)
                ? R.string.register_error_student_id : NO_ERROR);
        allOk &= showError(layoutPassword,
                passwordMessage(AuthValidator.checkRegisterPassword(password)));
        allOk &= showError(layoutConfirmPassword, AuthValidator.passwordsMatch(password, confirm)
                ? NO_ERROR : R.string.register_error_password_mismatch);

        if (allOk) {
            Toast.makeText(this, R.string.register_valid_input_message,
                    Toast.LENGTH_SHORT).show();
        }
    }

    @StringRes
    private int emailMessage(AuthValidator.EmailProblem problem) {
        switch (problem) {
            case EMPTY:
                return R.string.register_error_email_empty;
            case INVALID:
                return R.string.login_error_email_invalid;
            case NOT_UNIVERSITY:
                return R.string.register_error_email_university;
            default:
                return NO_ERROR;
        }
    }

    @StringRes
    private int passwordMessage(AuthValidator.PasswordProblem problem) {
        switch (problem) {
            case EMPTY:
                return R.string.register_error_password_empty;
            case TOO_SHORT:
                return R.string.register_error_password_short;
            default:
                return NO_ERROR;
        }
    }

    /** Shows or clears the error under a field. Returns true when there is no error. */
    private boolean showError(TextInputLayout layout, @StringRes int message) {
        layout.setError(message == NO_ERROR ? null : getString(message));
        return message == NO_ERROR;
    }

    private String textOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}