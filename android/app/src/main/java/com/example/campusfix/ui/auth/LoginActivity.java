package com.example.campusfix.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.LoginRequest;
import com.example.campusfix.data.model.LoginResponse;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiError;
import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.ui.admin.AdminHomeActivity;
import com.example.campusfix.ui.staff.StaffHomeActivity;
import com.example.campusfix.ui.student.StudentHomeActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Login screen. Checks the input, signs in through the backend and opens the right home. */
public class LoginActivity extends AppCompatActivity {

    private SessionManager session;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputEditText editEmail;
    private TextInputEditText editPassword;
    private Button buttonLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);

        // Already signed in on an earlier launch: skip this screen.
        if (session.isLoggedIn()) {
            if (openHomeFor(session.getRole())) {
                finish();
                return;
            }
            session.clear();
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        buttonLogin = findViewById(R.id.buttonLogin);

        buttonLogin.setOnClickListener(view -> onLoginClicked());
        findViewById(R.id.buttonRegister).setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));
        editPassword.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                onLoginClicked();
                return true;
            }
            return false;
        });
    }

    private void onLoginClicked() {
        String email = textOf(editEmail).trim();
        String password = textOf(editPassword);

        boolean emailOk = showEmailError(AuthValidator.checkLoginEmail(email));
        boolean passwordOk = showPasswordError(AuthValidator.checkLoginPassword(password));

        if (emailOk && passwordOk) {
            signIn(email, password);
        }
    }

    private void signIn(String email, String password) {
        setLoading(true);
        ApiClient.auth(this).login(new LoginRequest(email, password))
                .enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call,
                                           Response<LoginResponse> response) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        LoginResponse body = response.body();
                        if (response.isSuccessful() && body != null) {
                            onSignedIn(body);
                        } else {
                            showMessage(errorMessageOf(response));
                        }
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setLoading(false);
                        showMessage(getString(R.string.login_error_network));
                    }
                });
    }

    private void onSignedIn(LoginResponse body) {
        session.saveSession(body.token, body.userId, body.fullName, body.role);
        if (openHomeFor(body.role)) {
            finish();
        } else {
            session.clear();
            showMessage(getString(R.string.login_error_role_unsupported));
        }
    }

    /**
     * Opens the home screen for a role.
     *
     * @return false when that role has no screen in the app
     */
    private boolean openHomeFor(String role) {
        switch (RoleRouter.destinationFor(role)) {
            case STUDENT:
                startActivity(new Intent(this, StudentHomeActivity.class));
                return true;
            case STAFF:
                startActivity(new Intent(this, StaffHomeActivity.class));
                return true;
            case ADMIN:
                startActivity(new Intent(this, AdminHomeActivity.class));
                return true;
            default:
                return false;
        }
    }

    private String errorMessageOf(Response<LoginResponse> response) {
        String fallback = getString(R.string.login_error_generic);
        if (response.errorBody() == null) {
            return fallback;
        }
        try {
            return ApiError.messageFrom(response.errorBody().string(), fallback);
        } catch (IOException e) {
            return fallback;
        }
    }

    private void setLoading(boolean loading) {
        buttonLogin.setEnabled(!loading);
        buttonLogin.setText(loading ? R.string.login_signing_in : R.string.login_button);
    }

    private void showMessage(String message) {
        View root = findViewById(R.id.main);
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show();
    }

    private boolean showEmailError(AuthValidator.EmailProblem problem) {
        switch (problem) {
            case EMPTY:
                layoutEmail.setError(getString(R.string.login_error_email_empty));
                return false;
            case INVALID:
                layoutEmail.setError(getString(R.string.login_error_email_invalid));
                return false;
            default:
                layoutEmail.setError(null);
                return true;
        }
    }

    private boolean showPasswordError(AuthValidator.PasswordProblem problem) {
        if (problem == AuthValidator.PasswordProblem.EMPTY) {
            layoutPassword.setError(getString(R.string.login_error_password_empty));
            return false;
        }
        layoutPassword.setError(null);
        return true;
    }

    private String textOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}