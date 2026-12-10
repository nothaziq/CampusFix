package com.campusfix.repository;

import com.campusfix.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes tickets. Spring generates the code. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
}