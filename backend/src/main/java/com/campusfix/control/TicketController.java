package com.campusfix.control;

import com.campusfix.dto.LocationInfo;
import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.entity.User;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/** Creates tickets for students and lists them for every role. */
@Service
public class TicketController {

    private static final Logger LOG = LoggerFactory.getLogger(TicketController.class);
    private static final String DISPLAY_ID_PREFIX = "CF-";

    private final TicketRepository tickets;
    private final UserRepository users;

    public TicketController(TicketRepository tickets, UserRepository users) {
        this.tickets = tickets;
        this.users = users;
    }

    /**
     * Saves a new ticket in status REPORTED. The ticket is stored before anything else
     * happens to it, so a later failure (for example in the AI step) cannot lose it.
     *
     * @param reporterId the id of the signed-in student, taken from the token
     * @param request what the student filled in
     * @return the id, display id and status of the new ticket
     * @throws InvalidCredentialsException if the token's user no longer exists
     * @throws AccessDeniedException if the user is not a student
     */
    public TicketCreated submitTicket(Long reporterId, SubmitTicketRequest request) {
        User user = requireUser(reporterId);
        if (!(user instanceof Student reporter)) {
            throw new AccessDeniedException("Only students can report issues");
        }
        Location location = new Location(request.building(), request.floor(), request.room());
        Ticket ticket = new Ticket(reporter, request.title(), request.description(),
                location, request.category());

        Ticket saved = tickets.save(ticket);
        LOG.info("Ticket {} reported by student {}", saved.getTicketId(), reporterId);
        return new TicketCreated(saved.getTicketId(),
                DISPLAY_ID_PREFIX + saved.getTicketId(), saved.getStatus().name());
    }

    /**
     * Lists the tickets the caller may see: a student's own, a staff member's assigned
     * ones, or every ticket for an admin.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param statusFilter keep only tickets in this status; null keeps all
     * @return the matching tickets as list rows
     * @throws InvalidCredentialsException if the token's user no longer exists
     */
    public List<TicketSummary> listTickets(Long userId, TicketStatus statusFilter) {
        User user = requireUser(userId);
        List<Ticket> visible = switch (user.getRole()) {
            case STUDENT -> tickets.findByReporterUserId(userId);
            case STAFF -> tickets.findByAssigneeUserId(userId);
            case ADMIN -> tickets.findAll();
        };
        return visible.stream()
                .filter(ticket -> statusFilter == null || ticket.getStatus() == statusFilter)
                .map(TicketController::toSummary)
                .toList();
    }

    private User requireUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("Unknown user"));
    }

    private static TicketSummary toSummary(Ticket ticket) {
        Location where = ticket.getLocation();
        LocationInfo location = where == null ? null
                : new LocationInfo(where.getBuilding(), where.getFloor(), where.getRoom());
        return new TicketSummary(
                ticket.getTicketId(),
                DISPLAY_ID_PREFIX + ticket.getTicketId(),
                ticket.getTitle(),
                ticket.getStatus().name(),
                ticket.getCategory() == null ? null : ticket.getCategory().name(),
                ticket.getPriority() == null ? null : ticket.getPriority().name(),
                location,
                ticket.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant().toString());
    }
}