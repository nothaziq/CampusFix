package com.example.campusfix.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Login screen. Checks the input, then (in a later step) signs in through the backend. */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputEditText editEmail;
    private TextInputEditText editPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        Button buttonLogin = findViewById(R.id.buttonLogin);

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
            Toast.makeText(this, R.string.login_valid_input_message, Toast.LENGTH_SHORT).show();
        }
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