package com.example.campusfix.ui.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.push.PushPermission;
import com.example.campusfix.ui.auth.SignOut;
import com.example.campusfix.push.PushTokenSender;
import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.TicketRepository;
import com.example.campusfix.data.session.SessionManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Home screen of a staff member: counts and the list of assigned tickets. */
public class StaffHomeActivity extends AppCompatActivity {

    private StaffTicketAdapter adapter;
    private RecyclerView recycler;
    private TextView emptyText;
    private View progress;
    private View errorLayout;
    private TextView errorText;
    private TicketRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState == null) {
            PushPermission.requestIfNeeded(this);
            PushTokenSender.sendCurrentToken(this);
        }
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_staff_dashboard);
        findViewById(R.id.btnLogout).setOnClickListener(view -> SignOut.now(this));

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        showHeader();

        recycler = findViewById(R.id.assignedRecycler);
        emptyText = findViewById(R.id.tvEmptyQueue);
        progress = findViewById(R.id.progressStaff);
        errorLayout = findViewById(R.id.layoutStaffError);
        errorText = findViewById(R.id.tvStaffError);
        adapter = new StaffTicketAdapter();
        adapter.setOnTicketClick(ticket -> TicketManageActivity.start(this, ticket.getId()));
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
        findViewById(R.id.buttonStaffRetry).setOnClickListener(view -> loadAssignedTickets());

        repository = new TicketRepository(ApiClient.tickets(this),
                getString(R.string.staff_error_load),
                getString(R.string.staff_error_network));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAssignedTickets();
    }

    /** Asks the backend for the tickets assigned to the signed-in staff member. */
    private void loadAssignedTickets() {
        repository.loadTickets(null, this::onTicketsResult);
    }

    private void onTicketsResult(ApiResult<List<TicketSummary>> result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (result.isLoading()) {
            showLoading();
        } else if (result.isSuccess()) {
            showContent(result.getData());
        } else {
            showError(result.getMessage());
        }
    }

    private void showLoading() {
        progress.setVisibility(View.VISIBLE);
        errorLayout.setVisibility(View.GONE);
        emptyText.setVisibility(View.GONE);
    }

    private void showContent(List<TicketSummary> tickets) {
        progress.setVisibility(View.GONE);
        errorLayout.setVisibility(View.GONE);

        List<TicketSummary> sorted = StaffTicketQueue.sortByPriority(tickets);
        adapter.submit(sorted);
        setCount(R.id.tvAssignedCount,
                StaffTicketQueue.countWithStatus(sorted, "ASSIGNED", "REOPENED"));
        setCount(R.id.tvInProgressCount,
                StaffTicketQueue.countWithStatus(sorted, "IN_PROGRESS"));
        setCount(R.id.tvResolvedCount,
                StaffTicketQueue.countWithStatus(sorted, "RESOLVED"));

        boolean empty = sorted.isEmpty();
        emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showError(String message) {
        progress.setVisibility(View.GONE);
        if (adapter.getItemCount() > 0) {
            // Tickets are already on screen: keep them and only tell the user.
            Snackbar.make(findViewById(android.R.id.content), message,
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        recycler.setVisibility(View.GONE);
        emptyText.setVisibility(View.GONE);
        errorText.setText(message);
        errorLayout.setVisibility(View.VISIBLE);
    }

    private void showHeader() {
        String name = new SessionManager(this).getFullName();
        TextView greeting = findViewById(R.id.tvGreeting);
        greeting.setText(name == null
                ? getString(R.string.staff_greeting_placeholder)
                : getString(R.string.staff_greeting, name));
        Chip roleChip = findViewById(R.id.chipDepartment);
        roleChip.setText(R.string.staff_role_chip);
    }

    private void setCount(int viewId, int count) {
        TextView view = findViewById(viewId);
        view.setText(String.valueOf(count));
    }
}