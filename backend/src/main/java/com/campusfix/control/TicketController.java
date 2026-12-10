package com.campusfix.control;

import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/** Creates tickets for students and, in later steps, lists and shows them. */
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
        Student reporter = requireStudent(reporterId);
        Location location = new Location(request.building(), request.floor(), request.room());
        Ticket ticket = new Ticket(reporter, request.title(), request.description(),
                location, request.category());

        Ticket saved = tickets.save(ticket);
        LOG.info("Ticket {} reported by student {}", saved.getTicketId(), reporterId);
        return new TicketCreated(saved.getTicketId(),
                DISPLAY_ID_PREFIX + saved.getTicketId(), saved.getStatus().name());
    }

    private Student requireStudent(Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("Unknown user"));
        if (!(user instanceof Student student)) {
            throw new AccessDeniedException("Only students can report issues");
        }
        return student;
    }
}