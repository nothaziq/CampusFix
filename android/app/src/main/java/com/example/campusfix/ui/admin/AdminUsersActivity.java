package com.example.campusfix.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.campusfix.R;
import com.example.campusfix.data.model.CreateStaffRequest;
import com.example.campusfix.data.model.StaffSummary;
import com.example.campusfix.data.network.AdminApiService;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.UsersApiService;
import com.example.campusfix.data.repository.UsersRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/**
 * The admin Users screen (FR13): lists the staff accounts, adds a staff member and
 * deactivates an account. The backend checks every field and answers with a message under the
 * field when something is wrong.
 */
public class AdminUsersActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private UsersRepository users;
    private View progress;
    private View errorLayout;
    private TextView errorText;
    private View emptyText;
    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_admin_users);
        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        progress = findViewById(R.id.progressUsers);
        errorLayout = findViewById(R.id.layoutUsersError);
        errorText = findViewById(R.id.tvUsersError);
        emptyText = findViewById(R.id.tvUsersEmpty);
        container = findViewById(R.id.usersContainer);
        findViewById(R.id.btnUsersBack).setOnClickListener(view -> finish());
        findViewById(R.id.buttonUsersRetry).setOnClickListener(view -> loadStaff());
        findViewById(R.id.buttonUsersAdd).setOnClickListener(view -> showAddDialog());

        users = new UsersRepository(
                ApiClient.get(this).create(AdminApiService.class),
                ApiClient.get(this).create(UsersApiService.class),
                getString(R.string.users_error_load),
                getString(R.string.users_error_network));
        loadStaff();
    }

    private void loadStaff() {
        users.loadStaff(this::onStaffResult);
    }

    private void onStaffResult(ApiResult<List<StaffSummary>> result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        progress.setVisibility(result.isLoading() ? View.VISIBLE : View.GONE);
        if (result.isLoading()) {
            errorLayout.setVisibility(View.GONE);
        } else if (result.isError()) {
            errorText.setText(result.getMessage());
            errorLayout.setVisibility(View.VISIBLE);
        } else {
            errorLayout.setVisibility(View.GONE);
            showStaff(result.getData());
        }
    }

    private void showStaff(List<StaffSummary> staff) {
        container.removeAllViews();
        emptyText.setVisibility(staff.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (StaffSummary member : staff) {
            View row = inflater.inflate(R.layout.item_admin_user, container, false);
            ((TextView) row.findViewById(R.id.tvUserName)).setText(member.getFullName());
            ((TextView) row.findViewById(R.id.tvUserDetails)).setText(getString(
                    R.string.users_row_details, valueOrDash(member.getEmployeeId()),
                    valueOrDash(member.getDepartment())));
            ((TextView) row.findViewById(R.id.tvUserEmail)).setText(member.getEmail());
            boolean active = member.isActive();
            row.findViewById(R.id.tvUserStatus).setVisibility(
                    active && member.isAvailable() ? View.GONE : View.VISIBLE);
            Button deactivate = row.findViewById(R.id.buttonUserDeactivate);
            deactivate.setVisibility(active ? View.VISIBLE : View.GONE);
            deactivate.setOnClickListener(view -> confirmDeactivate(member));
            container.addView(row);
        }
    }

    private void confirmDeactivate(StaffSummary member) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.users_deactivate_title)
                .setMessage(getString(R.string.users_deactivate_message, member.getFullName()))
                .setNegativeButton(R.string.users_cancel, null)
                .setPositiveButton(R.string.users_deactivate, (dialog, which) ->
                        users.deactivate(member.getId(), result -> {
                            if (isFinishing() || isDestroyed() || result.isLoading()) {
                                return;
                            }
                            if (result.isSuccess()) {
                                showMessage(getString(R.string.users_deactivated,
                                        member.getFullName()));
                                loadStaff();
                            } else {
                                showMessage(result.getMessage());
                            }
                        }))
                .show();
    }

    private void showAddDialog() {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_add_staff, null);
        AutoCompleteTextView department = form.findViewById(R.id.editStaffDepartment);
        department.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
                getResources().getStringArray(R.array.users_departments)));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.users_create_title)
                .setView(form)
                .setNegativeButton(R.string.users_cancel, null)
                .setPositiveButton(R.string.users_create_save, null)
                .create();
        // Keep the dialog open when a field is missing, instead of closing it on every press.
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> submit(form, dialog)));
        dialog.show();
    }

    private void submit(View form, AlertDialog dialog) {
        String name = required(form, R.id.layoutStaffName);
        String email = required(form, R.id.layoutStaffEmail);
        String password = required(form, R.id.layoutStaffPassword);
        String employee = required(form, R.id.layoutStaffEmployee);
        String specialization = textOf(form, R.id.layoutStaffSpecialization);
        String department = required(form, R.id.layoutStaffDepartment);
        if (password != null && password.length() < MIN_PASSWORD_LENGTH) {
            ((TextInputLayout) form.findViewById(R.id.layoutStaffPassword))
                    .setError(getString(R.string.users_password_short));
            password = null;
        }
        if (name == null || email == null || password == null || employee == null
                || department == null) {
            return;
        }
        CreateStaffRequest request = new CreateStaffRequest(name, email, password, employee,
                specialization, department);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        users.createStaff(request, result -> {
            if (isFinishing() || isDestroyed() || result.isLoading()) {
                return;
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
            if (result.isSuccess()) {
                dialog.dismiss();
                showMessage(getString(R.string.users_created, result.getData().getFullName()));
                loadStaff();
            } else {
                showMessage(result.getMessage());
            }
        });
    }

    /** The trimmed text of a field, or null with an error under it when it is empty. */
    private String required(View form, int layoutId) {
        TextInputLayout layout = form.findViewById(layoutId);
        String text = textOf(form, layoutId);
        layout.setError(text.isEmpty() ? getString(R.string.users_required) : null);
        return text.isEmpty() ? null : text;
    }

    private static String textOf(View form, int layoutId) {
        TextInputLayout layout = form.findViewById(layoutId);
        CharSequence text = layout.getEditText() == null ? null : layout.getEditText().getText();
        return text == null ? "" : text.toString().trim();
    }

    private void showMessage(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }

    private String valueOrDash(String value) {
        return value == null || value.isEmpty() ? getString(R.string.review_value_placeholder)
                : value;
    }
}
