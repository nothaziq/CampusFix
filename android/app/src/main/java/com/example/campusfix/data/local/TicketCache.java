package com.example.campusfix.data.local;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.campusfix.data.model.TicketSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Keeps a copy of the ticket list on the phone. All database work runs off the main thread. */
public class TicketCache {

    /** Receives the saved list on the main thread. */
    public interface Callback {
        void onLoaded(List<TicketSummary> tickets);
    }

    private static final Executor DISK = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final TicketDao dao;

    public TicketCache(TicketDao dao) {
        this.dao = dao;
    }

    /** @return a cache backed by the phone's database */
    public static TicketCache create(Context context) {
        return new TicketCache(AppDatabase.get(context).ticketDao());
    }

    /**
     * Saves the list for this user, replacing the older copy.
     *
     * @param ownerId the signed-in user's id
     * @param tickets the full list as received from the api
     */
    public void save(long ownerId, List<TicketSummary> tickets) {
        List<TicketSummary> snapshot = new ArrayList<>(tickets);
        DISK.execute(() -> {
            List<CachedTicket> rows = new ArrayList<>();
            for (TicketSummary ticket : snapshot) {
                rows.add(CachedTicket.from(ownerId, ticket));
            }
            dao.replaceAll(ownerId, rows);
        });
    }

    /**
     * Reads the saved list for this user, newest first. The list is empty when nothing is saved.
     *
     * @param ownerId the signed-in user's id
     * @param callback called on the main thread with the saved list
     */
    public void load(long ownerId, Callback callback) {
        DISK.execute(() -> {
            List<TicketSummary> tickets = new ArrayList<>();
            for (CachedTicket row : dao.forOwner(ownerId)) {
                tickets.add(row.toSummary());
            }
            MAIN.post(() -> callback.onLoaded(tickets));
        });
    }
}