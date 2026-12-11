package com.campusfix.control;

import com.campusfix.dto.AnalyticsReport;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin-only operations on tickets in the review queue. */
@Service
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final TicketRepository tickets;
    private final UserRepository users;
    private final TicketEventPublisher events;
    private final AnalyticsCalculator calculator = new AnalyticsCalculator();

    /**
     * @param tickets where tickets are loaded and saved
     * @param users   where staff members are looked up
     * @param events  tells listeners about each status change after it is saved
     */
    public AdminController(TicketRepository tickets, UserRepository users,
                           TicketEventPublisher events) {
        this.tickets = tickets;
        this.users = users;
        this.events = events;
    }

    /**
     * Assigns a ticket from the review queue to a staff member, both given by id.
     *
     * @param ticketId the ticket to assign
     * @param staffId  the staff member who will work on it
     * @throws ValidationException if no staff id is given
     * @throws NotFoundException if the ticket or the staff member does not exist
     */
    @Transactional
    public void assignTicket(Long ticketId, Long staffId) {
        if (staffId == null) {
            throw new ValidationException("staffId", "Choose a staff member");
        }
        Ticket ticket = requireTicket(ticketId);
        assignTicket(ticket, requireStaff(staffId));
        tickets.save(ticket);
        events.publishPending(ticket);
    }

    /**
     * Moves a reviewed ticket to ASSIGNED and sets its assignee.
     *
     * <p>Precondition: the staff member exists and is available.
     *
     * @throws ValidationException if the staff member is missing or not available
     */
    public void assignTicket(Ticket ticket, Staff staff) {
        if (staff == null || !staff.isAvailable()) {
            throw new ValidationException("staffId", "This staff member is not available");
        }
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.assignTo(staff);
        log.info("Ticket assigned by admin");
    }

    /**
     * Rejects a ticket from the review queue, given by id.
     *
     * @param ticketId the ticket to reject
     * @param reason   why it is rejected; must not be blank
     * @throws ValidationException if the reason is blank
     * @throws NotFoundException if the ticket does not exist
     */
    @Transactional
    public void rejectTicket(Long ticketId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("reason", "A rejection reason is required");
        }
        Ticket ticket = requireTicket(ticketId);
        rejectTicket(ticket, reason);
        tickets.save(ticket);
        events.publishPending(ticket);
    }

    /**
     * Rejects a ticket from the review queue.
     *
     * <p>Precondition: ticket is not null and is UNDER_REVIEW; reason is not blank.
     * <p>Postcondition: ticket status is REJECTED and the reason is stored on it.
     *
     * @throws IllegalArgumentException if the ticket is null or the reason is blank
     */
    public void rejectTicket(Ticket ticket, String reason) {
        if (ticket == null) {
            throw new IllegalArgumentException("Ticket is required");
        }
        ticket.reject(reason);
        if (ticket.getStatus() != TicketStatus.REJECTED) {
            throw new IllegalStateException("Postcondition failed: ticket is not REJECTED");
        }
        log.info("Ticket rejected by admin");
    }

    /**
     * Builds the analytics figures over every ticket: counts by status and category, and
     * the average resolution time per department.
     *
     * @return the analytics report
     */
    @Transactional(readOnly = true)
    public AnalyticsReport getAnalytics() {
        List<Ticket> all = tickets.findAll();
        return new AnalyticsReport(all.size(),
                calculator.countByStatus(all),
                calculator.countByCategory(all),
                calculator.averageResolutionHoursByDepartment(all));
    }

    private Ticket requireTicket(Long ticketId) {
        return tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    private Staff requireStaff(Long staffId) {
        User user = users.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Staff member not found"));
        if (!(user instanceof Staff staff)) {
            throw new NotFoundException("Staff member not found");
        }
        return staff;
    }
}
