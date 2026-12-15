package com.example.campusfix.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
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
import com.example.campusfix.ui.common.CategoryIcon;
import com.example.campusfix.ui.common.TicketLabels;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Home screen of an admin: ticket counts, departments and the review queue. */
public class AdminHomeActivity extends AppCompatActivity {

    private ReviewQueueAdapter queueAdapter;
    private TicketRepository repository;
    private View progress;
    private View errorLayout;
    private TextView errorText;
    private boolean hasData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState == null) {
            PushPermission.requestIfNeeded(this);
            PushTokenSender.sendCurrentToken(this);
        }
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_admin_dashboard);
        findViewById(R.id.btnLogout).setOnClickListener(view -> SignOut.now(this));

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        showHeader();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_overview);
        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_analytics) {
                startActivity(new Intent(this, AnalyticsActivity.class));
                // Stay on Overview: the analytics screen opens on top of this one.
                return false;
            }
            if (item.getItemId() == R.id.nav_review) {
                scrollToReviewQueue();
                // The queue is part of this screen, so Overview stays selected.
                return false;
            }
            if (item.getItemId() == R.id.nav_users) {
                startActivity(new Intent(this, AdminUsersActivity.class));
                return false;
            }
            return item.getItemId() == R.id.nav_overview;
        });

        RecyclerView queue = findViewById(R.id.reviewQueue);
        queueAdapter = new ReviewQueueAdapter();
        queueAdapter.setOnTicketClick(ticket ->
                ReviewTicketActivity.start(this, ticket.getId()));
        queue.setLayoutManager(new LinearLayoutManager(this));
        queue.setAdapter(queueAdapter);

        progress = findViewById(R.id.progressAdmin);
        errorLayout = findViewById(R.id.layoutAdminError);
        errorText = findViewById(R.id.tvAdminError);
        findViewById(R.id.buttonAdminRetry).setOnClickListener(view -> loadTickets());
        findViewById(R.id.tvOpenReviewQueue).setOnClickListener(view -> scrollToReviewQueue());

        repository = new TicketRepository(ApiClient.tickets(this),
                getString(R.string.admin_home_error_load),
                getString(R.string.admin_home_error_network));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTickets();
    }

    /** Asks the backend for the tickets the admin may see. */
    private void loadTickets() {
        repository.loadTickets(null, this::onTicketsResult);
    }

    private void onTicketsResult(ApiResult<List<TicketSummary>> result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (result.isLoading()) {
            progress.setVisibility(View.VISIBLE);
            errorLayout.setVisibility(View.GONE);
        } else if (result.isSuccess()) {
            progress.setVisibility(View.GONE);
            errorLayout.setVisibility(View.GONE);
            hasData = true;
            showOverview(result.getData());
        } else {
            showError(result.getMessage());
        }
    }

    private void showError(String message) {
        progress.setVisibility(View.GONE);
        if (hasData) {
            // Numbers are already on screen: keep them and only tell the user.
            Snackbar.make(findViewById(android.R.id.content), message,
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        errorText.setText(message);
        errorLayout.setVisibility(View.VISIBLE);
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
        showReviewQueue(AdminOverview.pendingTickets(tickets));
    }

    private void showReviewQueue(List<TicketSummary> pending) {
        queueAdapter.submit(pending);
        View queue = findViewById(R.id.reviewQueue);
        View emptyText = findViewById(R.id.tvQueueEmpty);
        queue.setVisibility(pending.isEmpty() ? View.GONE : View.VISIBLE);
        emptyText.setVisibility(pending.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showDepartments(List<AdminOverview.DepartmentRow> rows) {
        LinearLayout container = findViewById(R.id.departmentContainer);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AdminOverview.DepartmentRow row : rows) {
            View item = inflater.inflate(R.layout.item_admin_department, container, false);
            TextView name = item.findViewById(R.id.tvDepartmentName);
            TextView counts = item.findViewById(R.id.tvDepartmentCounts);
            ImageView icon = item.findViewById(R.id.imageDepartment);
            icon.setImageResource(CategoryIcon.of(row.category));
            icon.setVisibility(View.VISIBLE);
            name.setText(TicketLabels.readable(row.category));
            counts.setText(getString(R.string.admin_department_counts, row.open, row.resolved));
            container.addView(item);
        }
        View emptyText = findViewById(R.id.tvDepartmentEmpty);
        emptyText.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Scrolls the dashboard so the review queue's heading is at the top of the screen. */
    private void scrollToReviewQueue() {
        NestedScrollView scroll = findViewById(R.id.adminScroll);
        View heading = (View) findViewById(R.id.tvOpenReviewQueue).getParent();
        scroll.post(() -> scroll.smoothScrollTo(0, offsetInside(heading, scroll)));
    }

    /** The distance from the top of the scrolling content to the top of a view inside it. */
    private static int offsetInside(View view, View scroll) {
        int top = 0;
        View current = view;
        while (current != null && current != scroll) {
            top += current.getTop();
            current = current.getParent() instanceof View ? (View) current.getParent() : null;
        }
        return top;
    }

    private void setCount(int viewId, int count) {
        TextView view = findViewById(viewId);
        view.setText(String.valueOf(count));
    }
}