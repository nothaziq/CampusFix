package com.example.campusfix.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.RegisterRequest;
import com.example.campusfix.data.model.RegisteredUser;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiError;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Registration screen for new students. Checks the input, then registers through the backend. */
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
    private Button buttonRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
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
        buttonRegister = findViewById(R.id.buttonRegister);

        buttonRegister.setOnClickListener(view -> onRegisterClicked());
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
            register(new RegisterRequest(fullName, email, password, studentId, "", 0));
        }
    }

    private void register(RegisterRequest request) {
        setLoading(true);
        ApiClient.auth(this).register(request).enqueue(new Callback<RegisteredUser>() {
            @Override
            public void onResponse(Call<RegisteredUser> call, Response<RegisteredUser> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                if (response.isSuccessful()) {
                    Toast.makeText(RegisterActivity.this, R.string.register_success,
                            Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    showServerError(readErrorBody(response));
                }
            }

            @Override
            public void onFailure(Call<RegisteredUser> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                showMessage(getString(R.string.register_error_network));
            }
        });
    }

    /** Puts the server's field messages under the matching fields, or shows one message. */
    private void showServerError(String rawBody) {
        Map<String, String> fieldErrors = ApiError.fieldErrorsFrom(rawBody);
        boolean shown = false;
        shown |= showServerFieldError(layoutFullName, fieldErrors.get("fullName"));
        shown |= showServerFieldError(layoutEmail, fieldErrors.get("email"));
        shown |= showServerFieldError(layoutStudentId, fieldErrors.get("studentId"));
        shown |= showServerFieldError(layoutPassword, fieldErrors.get("password"));
        if (!shown) {
            showMessage(ApiError.messageFrom(rawBody, getString(R.string.register_error_generic)));
        }
    }

    private boolean showServerFieldError(TextInputLayout layout, String message) {
        if (message == null) {
            return false;
        }
        layout.setError(message);
        return true;
    }

    private String readErrorBody(Response<RegisteredUser> response) {
        if (response.errorBody() == null) {
            return null;
        }
        try {
            return response.errorBody().string();
        } catch (IOException e) {
            return null;
        }
    }

    private void setLoading(boolean loading) {
        buttonRegister.setEnabled(!loading);
        buttonRegister.setText(loading ? R.string.register_creating : R.string.register_button);
    }

    private void showMessage(String message) {
        View root = findViewById(R.id.main);
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show();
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