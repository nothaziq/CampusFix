package com.campusfix.control;

import com.campusfix.entity.Staff;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Admin-only operations on tickets in the review queue. */
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    /** Moves a reviewed ticket to ASSIGNED and sets its assignee. */
    public void assignTicket(Ticket ticket, Staff staff) {
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.assignTo(staff);
        log.info("Ticket assigned by admin");
    }

    /** Rejects a ticket from the review queue with a reason. */
    public void rejectTicket(Ticket ticket, String reason) {
        ticket.reject(reason);
        log.info("Ticket rejected by admin");
    }
}