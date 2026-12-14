package com.example.campusfix.ui.student;

import android.widget.ImageView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.ui.common.CategoryIcon;
import com.example.campusfix.ui.common.TicketLabels;

import java.util.Objects;

public class TicketAdapter extends ListAdapter<TicketSummary, TicketAdapter.TicketViewHolder> {

    public interface OnTicketClickListener {
        void onTicketClick(TicketSummary ticket);
    }

    private final OnTicketClickListener listener;

    public TicketAdapter(OnTicketClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ticket, parent, false);
        return new TicketViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class TicketViewHolder extends RecyclerView.ViewHolder {
        private final TextView textTicketId;
        private final TextView textStatus;
        private final TextView textTitle;
        private final TextView textLocation;
        private final ImageView imageCategory;

        TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            textTicketId = itemView.findViewById(R.id.textTicketId);
            textStatus = itemView.findViewById(R.id.textStatus);
            textTitle = itemView.findViewById(R.id.textTitle);
            textLocation = itemView.findViewById(R.id.textLocation);
            imageCategory = itemView.findViewById(R.id.imageCategory);
        }

        void bind(TicketSummary ticket, OnTicketClickListener listener) {
            textTicketId.setText(ticket.getDisplayId());
            textTitle.setText(ticket.getTitle());

            imageCategory.setImageResource(CategoryIcon.of(ticket.getCategory()));
            imageCategory.setContentDescription(TicketLabels.readable(ticket.getCategory()));

            TicketSummary.Location loc = ticket.getLocation();
            if (loc != null) {
                textLocation.setText(itemView.getContext().getString(
                        R.string.ticket_location_format,
                        loc.getBuilding(), loc.getFloor(), loc.getRoom()));
            } else {
                textLocation.setText("");
                textLocation.setVisibility(View.GONE);
            }

            textLocation.setVisibility(loc != null ? View.VISIBLE : View.GONE);

            StatusPill.bind(textStatus, ticket.getStatus());
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTicketClick(ticket);
                }
            });
        }
    }

    private static final DiffUtil.ItemCallback<TicketSummary> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TicketSummary>() {
                @Override
                public boolean areItemsTheSame(@NonNull TicketSummary oldItem,
                                               @NonNull TicketSummary newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull TicketSummary oldItem,
                                                  @NonNull TicketSummary newItem) {
                    return Objects.equals(oldItem.getDisplayId(), newItem.getDisplayId())
                            && Objects.equals(oldItem.getTitle(), newItem.getTitle())
                            && Objects.equals(oldItem.getStatus(), newItem.getStatus())
                            && Objects.equals(oldItem.getCategory(), newItem.getCategory());
                }
            };
}