package com.example.campusfix.ui.student;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.google.android.material.chip.ChipGroup;

import java.util.Arrays;
import java.util.List;

/** My Tickets tab for students: the list of their tickets with a status filter. */
public class MyTicketsFragment extends Fragment {

    private TicketAdapter adapter;
    private ChipGroup chipGroup;
    private View recycler;
    private View layoutEmpty;
    private View layoutError;
    private View progress;
    private TextView textEmptyTitle;
    private TextView textEmptyBody;
    private TextView textErrorMessage;
    private List<TicketSummary> allTickets = Arrays.asList();

    public MyTicketsFragment() {
        super(R.layout.fragment_student_tickets);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new TicketAdapter(ticket -> {
            // The detail screen is added in feature/ticket-detail-screen.
        });
        RecyclerView list = view.findViewById(R.id.recyclerTickets);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        recycler = list;

        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        layoutError = view.findViewById(R.id.layoutError);
        progress = view.findViewById(R.id.progressLoading);
        textEmptyTitle = view.findViewById(R.id.textEmptyTitle);
        textEmptyBody = view.findViewById(R.id.textEmptyBody);
        textErrorMessage = view.findViewById(R.id.textErrorMessage);
        view.findViewById(R.id.buttonRetry).setOnClickListener(button -> loadTickets());

        chipGroup = view.findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> showTickets());

        loadTickets();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // The selected chip is restored by now, so the list matches it after a rotation.
        showTickets();
    }

    /** Temporary sample data, replaced by the real list in "load tickets from the api". */
    private void loadTickets() {
        allTickets = sampleTickets();
        showTickets();
    }

    private TicketFilter selectedFilter() {
        int id = chipGroup.getCheckedChipId();
        if (id == R.id.chipPending) {
            return TicketFilter.PENDING;
        }
        if (id == R.id.chipInProgress) {
            return TicketFilter.IN_PROGRESS;
        }
        if (id == R.id.chipResolved) {
            return TicketFilter.RESOLVED;
        }
        return TicketFilter.ALL;
    }

    /** Shows the tickets the selected chip keeps, or the empty state when there are none. */
    private void showTickets() {
        List<TicketSummary> visible = selectedFilter().apply(allTickets);
        adapter.submitList(visible);
        if (visible.isEmpty()) {
            boolean noTicketsAtAll = allTickets.isEmpty();
            textEmptyTitle.setText(noTicketsAtAll
                    ? R.string.student_home_empty_title : R.string.tickets_empty_filtered_title);
            textEmptyBody.setText(noTicketsAtAll
                    ? R.string.student_home_empty_body : R.string.tickets_empty_filtered_body);
            show(layoutEmpty);
        } else {
            show(recycler);
        }
    }

    private void showError(String message) {
        textErrorMessage.setText(message);
        show(layoutError);
    }

    private void showLoading() {
        show(progress);
    }

    /** Shows exactly one of the four areas and hides the others. */
    private void show(View visibleView) {
        for (View area : new View[] {recycler, layoutEmpty, layoutError, progress}) {
            area.setVisibility(area == visibleView ? View.VISIBLE : View.GONE);
        }
    }

    private static List<TicketSummary> sampleTickets() {
        return Arrays.asList(
                new TicketSummary(1024, "CF-1024", "Broken light in classroom", "IN_PROGRESS",
                        "ELECTRICAL", "HIGH",
                        new TicketSummary.Location("Block A", "2", "204"), "2026-12-01T08:45:00Z"),
                new TicketSummary(1023, "CF-1023", "Water leakage in washroom", "REPORTED",
                        "PLUMBING", "MEDIUM",
                        new TicketSummary.Location("Block B", "1", "Washroom"), "2026-11-30T10:10:00Z"),
                new TicketSummary(1021, "CF-1021", "Wi-Fi not working in library", "ASSIGNED",
                        "NETWORK_IT", "MEDIUM",
                        new TicketSummary.Location("Central Library", "3", "Reading hall"), "2026-11-29T14:20:00Z"),
                new TicketSummary(1018, "CF-1018", "Damaged classroom chair", "RESOLVED",
                        "FURNITURE", "LOW",
                        new TicketSummary.Location("Block A", "1", "112"), "2026-11-26T09:00:00Z"),
                new TicketSummary(1015, "CF-1015", "Overflowing bin in cafeteria", "CLOSED",
                        "CLEANING", "LOW",
                        new TicketSummary.Location("Cafeteria", "0", "Main hall"), "2026-11-24T12:30:00Z"));
    }
}