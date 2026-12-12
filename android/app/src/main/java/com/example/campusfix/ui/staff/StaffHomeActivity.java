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
    private TicketRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_staff_dashboard);

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        showHeader();

        recycler = findViewById(R.id.assignedRecycler);
        emptyText = findViewById(R.id.tvEmptyQueue);
        adapter = new StaffTicketAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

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
        if (result.isSuccess()) {
            showTickets(result.getData());
        } else if (result.isError()) {
            Snackbar.make(findViewById(android.R.id.content), result.getMessage(),
                    Snackbar.LENGTH_LONG).show();
        }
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

    private void showTickets(List<TicketSummary> tickets) {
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

    private void setCount(int viewId, int count) {
        TextView view = findViewById(viewId);
        view.setText(String.valueOf(count));
    }
}