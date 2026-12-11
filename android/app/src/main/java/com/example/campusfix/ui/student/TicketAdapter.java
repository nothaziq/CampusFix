package com.example.campusfix.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketSummary;
import com.google.android.material.color.MaterialColors;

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

        TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            textTicketId = itemView.findViewById(R.id.textTicketId);
            textStatus = itemView.findViewById(R.id.textStatus);
            textTitle = itemView.findViewById(R.id.textTitle);
            textLocation = itemView.findViewById(R.id.textLocation);
        }

        void bind(TicketSummary ticket, OnTicketClickListener listener) {
            textTicketId.setText(ticket.getDisplayId());
            textTitle.setText(ticket.getTitle());

            TicketSummary.Location loc = ticket.getLocation();
            if (loc != null) {
                textLocation.setText(itemView.getContext().getString(
                        R.string.ticket_location_format,
                        loc.getBuilding(), loc.getFloor(), loc.getRoom()));
            } else {
                textLocation.setText("");
            }

            bindStatus(ticket.getStatus());
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTicketClick(ticket);
                }
            });
        }

        private void bindStatus(String status) {
            @StringRes int label;
            @DrawableRes int background;
            @AttrRes int textColor;

            String value = status == null ? "" : status;
            switch (value) {
                case "UNDER_REVIEW":
                    label = R.string.ticket_status_under_review;
                    background = R.drawable.bg_status_info;
                    textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
                    break;
                case "ASSIGNED":
                    label = R.string.ticket_status_assigned;
                    background = R.drawable.bg_status_info;
                    textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
                    break;
                case "IN_PROGRESS":
                    label = R.string.ticket_status_in_progress;
                    background = R.drawable.bg_status_info;
                    textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
                    break;
                case "RESOLVED":
                    label = R.string.ticket_status_resolved;
                    background = R.drawable.bg_status_success;
                    textColor = R.attr.colorOnSuccessContainer;
                    break;
                case "CLOSED":
                    label = R.string.ticket_status_closed;
                    background = R.drawable.bg_status_success;
                    textColor = R.attr.colorOnSuccessContainer;
                    break;
                case "REOPENED":
                    label = R.string.ticket_status_reopened;
                    background = R.drawable.bg_status_warning;
                    textColor = R.attr.colorOnWarningContainer;
                    break;
                case "REJECTED":
                    label = R.string.ticket_status_rejected;
                    background = R.drawable.bg_status_error;
                    textColor = com.google.android.material.R.attr.colorOnErrorContainer;
                    break;
                case "REPORTED":
                default:
                    label = R.string.ticket_status_reported;
                    background = R.drawable.bg_status_neutral;
                    textColor = com.google.android.material.R.attr.colorOnSurfaceVariant;
                    break;
            }

            textStatus.setText(label);
            textStatus.setBackgroundResource(background);
            textStatus.setTextColor(MaterialColors.getColor(textStatus, textColor));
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
                            && Objects.equals(oldItem.getStatus(), newItem.getStatus());
                }
            };
}