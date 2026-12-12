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
import com.example.campusfix.data.session.SessionManager;
import com.google.android.material.chip.Chip;

import java.util.Arrays;
import java.util.List;

/** Home screen of a staff member: counts and the list of assigned tickets. */
public class StaffHomeActivity extends AppCompatActivity {

    private StaffTicketAdapter adapter;
    private RecyclerView recycler;
    private TextView emptyText;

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

        showTickets(sampleTickets());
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
        setCount(R.id.tvInProgressCount, StaffTicketQueue.countWithStatus(sorted, "IN_PROGRESS"));
        setCount(R.id.tvResolvedCount, StaffTicketQueue.countWithStatus(sorted, "RESOLVED"));

        boolean empty = sorted.isEmpty();
        emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void setCount(int viewId, int count) {
        TextView view = findViewById(viewId);
        view.setText(String.valueOf(count));
    }

    /** Temporary sample data. The staff-api branch replaces it with tickets from the backend. */
    private List<TicketSummary> sampleTickets() {
        return Arrays.asList(
                new TicketSummary(1, "CF-1024", "Broken light in classroom", "IN_PROGRESS",
                        "ELECTRICAL", "HIGH",
                        new TicketSummary.Location("Block A", "Floor 2", "Room 204"),
                        "2026-12-01T08:45:00"),
                new TicketSummary(2, "CF-1023", "Loose power socket in lab", "ASSIGNED",
                        "ELECTRICAL", "MEDIUM",
                        new TicketSummary.Location("Block A", "Floor 1", "Lab 103"),
                        "2026-12-01T09:10:00"),
                new TicketSummary(3, "CF-1019", "Emergency exit sign is out", "ASSIGNED",
                        "ELECTRICAL", "LOW",
                        new TicketSummary.Location("Block B", "Ground floor", ""),
                        "2026-11-29T14:00:00"),
                new TicketSummary(4, "CF-1015", "Sparking socket in corridor", "REOPENED",
                        "ELECTRICAL", "CRITICAL",
                        new TicketSummary.Location("Block C", "Floor 3", "Corridor"),
                        "2026-11-28T11:30:00"),
                new TicketSummary(5, "CF-1011", "Projector power cable", "RESOLVED",
                        "ELECTRICAL", "LOW",
                        new TicketSummary.Location("Block A", "Floor 2", "Room 210"),
                        "2026-11-26T10:00:00"));
    }
}