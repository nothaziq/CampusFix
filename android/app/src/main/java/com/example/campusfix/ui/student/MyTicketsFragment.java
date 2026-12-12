package com.example.campusfix.ui.student;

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
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** My Tickets tab for students: their tickets from the backend, with a status filter. */
public class MyTicketsFragment extends Fragment {

    private TicketViewModel viewModel;
    private TicketAdapter adapter;
    private ChipGroup chipGroup;
    private View recycler;
    private View layoutEmpty;
    private View layoutError;
    private View progress;
    private TextView textEmptyTitle;
    private TextView textEmptyBody;
    private TextView textErrorMessage;
    private List<TicketSummary> allTickets = new ArrayList<>();

    public MyTicketsFragment() {
        super(R.layout.fragment_student_tickets);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new TicketAdapter(ticket -> startActivity(
                TicketDetailActivity.newIntent(requireContext(), ticket.getId())));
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

        chipGroup = view.findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> showTickets());

        // The ViewModel survives rotation, so the list is not downloaded again each time.
        viewModel = new ViewModelProvider(this).get(TicketViewModel.class);
        viewModel.getTickets().observe(getViewLifecycleOwner(), this::render);
        view.findViewById(R.id.buttonRetry).setOnClickListener(button ->
                viewModel.loadTickets(null));
        if (viewModel.getTickets().getValue() == null) {
            viewModel.loadTickets(null);
        }
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // The selected chip is restored by now, so the list matches it after a rotation.
        showTickets();
    }

    /** Shows whichever state the request is in: loading, the tickets, or an error. */
    private void render(ApiResult<List<TicketSummary>> result) {
        if (result.isLoading()) {
            showLoading();
        } else if (result.isError()) {
            showError(result.getMessage());
        } else {
            allTickets = result.getData() == null
                    ? new ArrayList<>() : result.getData();
            showTickets();
        }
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
}