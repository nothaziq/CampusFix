package com.example.campusfix.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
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
import com.example.campusfix.ui.common.TicketLabels;
import com.example.campusfix.ui.staff.StaffTicketAdapter;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Arrays;
import java.util.List;

/** Home screen of an admin: ticket counts, a department overview and the review queue. */
public class AdminHomeActivity extends AppCompatActivity {

    private final StaffTicketAdapter queueAdapter = new StaffTicketAdapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_admin_dashboard);

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        showHeader();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_overview);

        RecyclerView queue = findViewById(R.id.reviewQueue);
        queue.setLayoutManager(new LinearLayoutManager(this));
        queue.setAdapter(queueAdapter);

        showOverview(sampleTickets());
    }

    private void showHeader() {
        String name = new SessionManager(this).getFullName();
        TextView who = findViewById(R.id.tvUniversity);
        if (name != null) {
            who.setText(name);
        }
    }

    private void showOverview(List<TicketSummary> tickets) {
        setCount(R.id.tvTotalCount, AdminOverview.total(tickets));
        setCount(R.id.tvPendingCount, AdminOverview.pendingReview(tickets));
        setCount(R.id.tvAssignedCount, AdminOverview.assigned(tickets));
        setCount(R.id.tvResolvedCount, AdminOverview.resolved(tickets));
        showDepartments(AdminOverview.byCategory(tickets));
        showReviewQueue(tickets);
    }

    private void showReviewQueue(List<TicketSummary> tickets) {
        List<TicketSummary> waiting = AdminOverview.reviewQueue(tickets);
        queueAdapter.submit(waiting);
        View emptyText = findViewById(R.id.tvQueueEmpty);
        emptyText.setVisibility(waiting.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showDepartments(List<AdminOverview.DepartmentRow> rows) {
        LinearLayout container = findViewById(R.id.departmentContainer);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AdminOverview.DepartmentRow row : rows) {
            View item = inflater.inflate(R.layout.item_admin_department, container, false);
            TextView name = item.findViewById(R.id.tvDepartmentName);
            TextView counts = item.findViewById(R.id.tvDepartmentCounts);
            name.setText(TicketLabels.readable(row.category));
            counts.setText(getString(R.string.admin_department_counts, row.open, row.resolved));
            container.addView(item);
        }
        View emptyText = findViewById(R.id.tvDepartmentEmpty);
        emptyText.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setCount(int viewId, int count) {
        TextView view = findViewById(viewId);
        view.setText(String.valueOf(count));
    }

    /** Temporary sample data. The admin-api-client branch replaces it with the backend's. */
    private List<TicketSummary> sampleTickets() {
        return Arrays.asList(
                new TicketSummary(1, "CF-1024", "Broken light in classroom", "UNDER_REVIEW",
                        "ELECTRICAL", "HIGH",
                        new TicketSummary.Location("Block A", "Floor 2", "Room 204"),
                        "2026-12-01T08:45:00"),
                new TicketSummary(2, "CF-1023", "Water leakage in washroom", "UNDER_REVIEW",
                        "PLUMBING", "MEDIUM",
                        new TicketSummary.Location("Block B", "Floor 1", "Washroom"),
                        "2026-11-30T10:20:00"),
                new TicketSummary(3, "CF-1021", "Wi-Fi not working in library", "IN_PROGRESS",
                        "NETWORK_IT", "HIGH",
                        new TicketSummary.Location("Central Library", "Floor 3", ""),
                        "2026-11-29T09:00:00"),
                new TicketSummary(4, "CF-1018", "Damaged classroom chair", "RESOLVED",
                        "FURNITURE", "LOW",
                        new TicketSummary.Location("Block A", "Floor 1", "Room 105"),
                        "2026-11-26T13:15:00"),
                new TicketSummary(5, "CF-1015", "Overflowing bin in cafeteria", "CLOSED",
                        "CLEANING", "LOW",
                        new TicketSummary.Location("Cafeteria", "Ground floor", ""),
                        "2026-11-24T12:00:00"),
                new TicketSummary(6, "CF-1012", "Projector power cable", "ASSIGNED",
                        "ELECTRICAL", "MEDIUM",
                        new TicketSummary.Location("Block C", "Floor 2", "Room 210"),
                        "2026-11-23T08:30:00"));
    }
}