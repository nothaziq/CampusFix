package com.example.campusfix.ui.student;

import android.os.Bundle;
import android.view.View;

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
        RecyclerView recycler = view.findViewById(R.id.recyclerTickets);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        chipGroup = view.findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> showTickets());

        // Temporary sample data, replaced by the real list in "load tickets from the api".
        allTickets = sampleTickets();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // The selected chip is restored by now, so the list matches it after a rotation.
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

    private void showTickets() {
        adapter.submitList(selectedFilter().apply(allTickets));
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