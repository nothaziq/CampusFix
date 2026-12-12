package com.example.campusfix.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.data.network.ApiResult;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.example.campusfix.data.session.SessionManager;

import java.util.ArrayList;
import java.util.List;

/** Home tab for students. Shows the greeting and recent tickets. */
public class StudentHomeFragment extends Fragment {

    private static final int RECENT_COUNT = 3;

    private TicketViewModel viewModel;
    private TicketAdapter adapter;
    private View cardEmptyState;
    private View recycler;

    public StudentHomeFragment() {
        super(R.layout.fragment_student_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String name = new SessionManager(requireContext()).getFullName();
        if (name != null && !name.trim().isEmpty()) {
            TextView greeting = view.findViewById(R.id.textGreeting);
            greeting.setText(getString(R.string.student_home_greeting_name, name.trim()));
        }
        view.findViewById(R.id.buttonReportIssue).setOnClickListener(button ->
                startActivity(new Intent(requireContext(), ReportIssueActivity.class)));
        view.findViewById(R.id.buttonViewAll).setOnClickListener(button -> openMyTickets());

        adapter = new TicketAdapter(ticket -> startActivity(
                TicketDetailActivity.newIntent(requireContext(), ticket.getId())));
        RecyclerView list = view.findViewById(R.id.recyclerRecentTickets);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        recycler = list;
        cardEmptyState = view.findViewById(R.id.cardEmptyState);

        viewModel = new ViewModelProvider(this).get(TicketViewModel.class);
        viewModel.getTickets().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Reload every time, so a ticket that was just reported shows up.
        viewModel.loadTickets(null);
    }

    private void render(ApiResult<List<TicketSummary>> result) {
        if (result.isLoading()) {
            return; // keep what is on screen
        }
        if (result.isError()) {
            Snackbar.make(requireView(), result.getMessage(), Snackbar.LENGTH_LONG).show();
            return;
        }
        List<TicketSummary> newest = result.getData() == null
                ? new ArrayList<>() : new ArrayList<>(result.getData());
        newest.sort((a, b) -> Long.compare(b.getId(), a.getId()));
        if (newest.size() > RECENT_COUNT) {
            newest = new ArrayList<>(newest.subList(0, RECENT_COUNT));
        }
        adapter.submitList(newest);
        cardEmptyState.setVisibility(newest.isEmpty() ? View.VISIBLE : View.GONE);
        recycler.setVisibility(newest.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openMyTickets() {
        BottomNavigationView navigation =
                requireActivity().findViewById(R.id.bottomNavigation);
        navigation.setSelectedItemId(R.id.nav_tickets);
    }
}