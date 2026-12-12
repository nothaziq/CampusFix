package com.example.campusfix.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

/** The queries for the saved ticket list. Call them from a background thread. */
@Dao
public abstract class TicketDao {

    @Query("SELECT * FROM cached_tickets WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    public abstract List<CachedTicket> forOwner(long ownerId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract void insertAll(List<CachedTicket> tickets);

    @Query("DELETE FROM cached_tickets WHERE ownerId = :ownerId")
    protected abstract void deleteForOwner(long ownerId);

    /** Replaces everything saved for this user with the fresh list, all or nothing. */
    @Transaction
    public void replaceAll(long ownerId, List<CachedTicket> tickets) {
        deleteForOwner(ownerId);
        insertAll(tickets);
    }
}