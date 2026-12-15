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

import com.example.campusfix.R;
import com.example.campusfix.data.model.AnalyticsReport;
import com.example.campusfix.data.network.AnalyticsApiService;
import com.example.campusfix.data.network.ApiClient;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.repository.AnalyticsRepository;
import com.example.campusfix.ui.common.TicketLabels;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collection;
import java.util.Map;

/** Shows ticket counts by status and category and the average resolution time. */
public class AnalyticsActivity extends AppCompatActivity {

    private AnalyticsRepository repository;
    private View progress;
    private View errorLayout;
    private View content;
    private TextView errorText;
    private boolean hasData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_analytics);

        View root = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btnAnalyticsBack).setOnClickListener(view -> finish());

        progress = findViewById(R.id.progressAnalytics);
        errorLayout = findViewById(R.id.layoutAnalyticsError);
        content = findViewById(R.id.contentAnalytics);
        errorText = findViewById(R.id.tvAnalyticsError);
        findViewById(R.id.buttonAnalyticsRetry).setOnClickListener(view -> loadReport());

        repository = new AnalyticsRepository(
                ApiClient.get(this).create(AnalyticsApiService.class),
                getString(R.string.analytics_error_load),
                getString(R.string.analytics_error_network));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadReport();
    }

    /** Asks the backend for the report. */
    private void loadReport() {
        repository.loadReport(this::onReportResult);
    }

    private void onReportResult(ApiResult<AnalyticsReport> result) {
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
            showReport(result.getData());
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

    private void showReport(AnalyticsReport report) {
        content.setVisibility(View.VISIBLE);

        TextView total = findViewById(R.id.tvAnalyticsTotal);
        total.setText(String.valueOf(report.getTotalTickets()));

        LinearLayout statusRows = findViewById(R.id.analyticsStatusContainer);
        statusRows.removeAllViews();
        long statusMax = largest(report.getCountsByStatus().values());
        for (Map.Entry<String, Long> entry : report.getCountsByStatus().entrySet()) {
            addBarRow(statusRows, TicketLabels.readable(entry.getKey()),
                    entry.getValue(), statusMax);
        }

        LinearLayout categoryRows = findViewById(R.id.analyticsCategoryContainer);
        categoryRows.removeAllViews();
        long categoryMax = largest(report.getCountsByCategory().values());
        for (Map.Entry<String, Long> entry : report.getCountsByCategory().entrySet()) {
            addBarRow(categoryRows, TicketLabels.readable(entry.getKey()),
                    entry.getValue(), categoryMax);
        }

        LinearLayout departmentRows = findViewById(R.id.analyticsDepartmentContainer);
        departmentRows.removeAllViews();
        Map<String, Double> hours = report.getAverageResolutionHoursByDepartment();
        for (Map.Entry<String, Double> entry : hours.entrySet()) {
            addRow(departmentRows, entry.getKey(),
                    getString(R.string.analytics_hours, entry.getValue()));
        }
        findViewById(R.id.tvAnalyticsNoDepartments)
                .setVisibility(hours.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Adds one "name ... value" row to a card. */
    private void addRow(LinearLayout container, String name, String value) {
        View row = LayoutInflater.from(this)
                .inflate(R.layout.item_admin_department, container, false);
        TextView nameView = row.findViewById(R.id.tvDepartmentName);
        TextView valueView = row.findViewById(R.id.tvDepartmentCounts);
        nameView.setText(name);
        valueView.setText(value);
        container.addView(row);
    }

    /** @return the biggest value in the list, or 1 so a bar is never divided by zero */
    private static long largest(Collection<Long> values) {
        long max = 1;
        for (long value : values) {
            if (value > max) {
                max = value;
            }
        }
        return max;
    }

    /** Adds one "name ... count" row with a bar sized against the biggest count. */
    private void addBarRow(LinearLayout container, String name, long value, long max) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_bar_row, container, false);
        ((TextView) row.findViewById(R.id.tvBarName)).setText(name);
        ((TextView) row.findViewById(R.id.tvBarValue)).setText(String.valueOf(value));
        LinearProgressIndicator bar = row.findViewById(R.id.barValue);
        bar.setMax((int) max);
        bar.setProgressCompat((int) value, false);
        container.addView(row);
    }
}