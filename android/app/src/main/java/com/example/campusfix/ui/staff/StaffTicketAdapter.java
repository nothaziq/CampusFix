package com.example.campusfix.ui.staff;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.ui.common.TicketLabels;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/** Shows the staff member's tickets as a list of cards. */
public class StaffTicketAdapter extends RecyclerView.Adapter<StaffTicketAdapter.Holder> {

    /** Called when the staff member taps a ticket. */
    public interface OnTicketClick {
        void onTicketClick(TicketSummary ticket);
    }

    private List<TicketSummary> tickets = new ArrayList<>();
    private OnTicketClick listener;

    /** Sets what happens when a card is tapped. */
    public void setOnTicketClick(OnTicketClick listener) {
        this.listener = listener;
    }

    /** Replaces the list shown on screen. */
    public void submit(List<TicketSummary> newTickets) {
        tickets = new ArrayList<>(newTickets);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff_ticket, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TicketSummary ticket = tickets.get(position);
        holder.id.setText(ticket.getDisplayId());
        holder.status.setText(TicketLabels.readable(ticket.getStatus()));
        holder.title.setText(ticket.getTitle());
        holder.location.setText(TicketLabels.location(ticket.getLocation()));
        holder.priority.setText(holder.itemView.getContext().getString(
                R.string.staff_priority_format, TicketLabels.readable(ticket.getPriority())));
        holder.itemView.setOnClickListener(view -> {
            if (listener != null) {
                listener.onTicketClick(ticket);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tickets.size();
    }

    /** Holds the views of one card. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView id;
        final Chip status;
        final TextView title;
        final TextView location;
        final TextView priority;

        Holder(@NonNull View itemView) {
            super(itemView);
            id = itemView.findViewById(R.id.tvTicketId);
            status = itemView.findViewById(R.id.chipStatus);
            title = itemView.findViewById(R.id.tvTicketTitle);
            location = itemView.findViewById(R.id.tvTicketLocation);
            priority = itemView.findViewById(R.id.tvTicketPriority);
        }
    }
}