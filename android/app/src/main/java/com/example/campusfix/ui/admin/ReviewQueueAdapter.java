package com.example.campusfix.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.ui.common.CategoryIcon;
import com.example.campusfix.ui.common.PriorityPill;
import com.example.campusfix.ui.common.TicketLabels;

import java.util.ArrayList;
import java.util.List;

/** Shows the tickets that wait for an admin's review as a list of cards. */
public class ReviewQueueAdapter extends RecyclerView.Adapter<ReviewQueueAdapter.Holder> {

    /** Called when the admin taps a ticket. */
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
                .inflate(R.layout.item_review_ticket, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TicketSummary ticket = tickets.get(position);
        android.content.Context context = holder.itemView.getContext();
        holder.id.setText(ticket.getDisplayId());
        PriorityPill.bind(holder.priority, ticket.getPriority());
        holder.title.setText(ticket.getTitle());
        String where = TicketLabels.location(ticket.getLocation());
        holder.location.setText(where);
        holder.location.setVisibility(where.isEmpty() ? View.GONE : View.VISIBLE);
        holder.category.setText(context.getString(
                R.string.admin_queue_category, TicketLabels.readable(ticket.getCategory())));
        holder.icon.setImageResource(CategoryIcon.of(ticket.getCategory()));
        holder.icon.setContentDescription(TicketLabels.readable(ticket.getCategory()));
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
        final ImageView icon;
        final TextView id;
        final TextView priority;
        final TextView title;
        final TextView location;
        final TextView category;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imageCategory);
            id = itemView.findViewById(R.id.tvQueueId);
            priority = itemView.findViewById(R.id.tvQueuePriority);
            title = itemView.findViewById(R.id.tvQueueTitle);
            location = itemView.findViewById(R.id.tvQueueLocation);
            category = itemView.findViewById(R.id.tvQueueCategory);
        }
    }

    @Override
    public int getItemCount() {
        return tickets.size();
    }

    /** Holds the views of one card. */
    static class Holder extends RecyclerView.ViewHolder {
        final TextView id;
        final TextView priority;
        final TextView title;
        final TextView location;
        final TextView category;

        Holder(@NonNull View itemView) {
            super(itemView);
            id = itemView.findViewById(R.id.tvQueueId);
            priority = itemView.findViewById(R.id.tvQueuePriority);
            title = itemView.findViewById(R.id.tvQueueTitle);
            location = itemView.findViewById(R.id.tvQueueLocation);
            category = itemView.findViewById(R.id.tvQueueCategory);
        }
    }
}