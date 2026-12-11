package com.campusfix.control;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEvent;
import com.campusfix.event.TicketListener;
import com.campusfix.gateway.NotificationGateway;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Tells people about ticket changes (FR12). It is a {@link TicketListener}, so it hears every
 * status change through the Observer pattern and sends pushes through the
 * {@link NotificationGateway} adapter.
 */
@Service
public class NotificationController implements TicketListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);
    private static final String DISPLAY_ID_PREFIX = "CF-";

    private final TicketRepository tickets;
    private final UserRepository users;
    private final NotificationGateway gateway;

    /**
     * @param tickets where the changed ticket is loaded
     * @param users   where admins are found for review notifications
     * @param gateway sends the push notifications
     */
    public NotificationController(TicketRepository tickets, UserRepository users,
                                  NotificationGateway gateway) {
        this.tickets = tickets;
        this.users = users;
        this.gateway = gateway;
    }

    @Override
    public void onStatusChanged(TicketEvent event) {
        notifyStatusChange(event);
    }

    /**
     * Notifies everyone who needs to know about one status change:
     * the student on assignment, progress, resolution and rejection; the staff member on
     * assignment, reopening and closing; every admin when a ticket needs review.
     *
     * @param event the status change
     * @return how many people were notified
     */
    public int notifyStatusChange(TicketEvent event) {
        if (event.ticketId() == null) {
            return 0;
        }
        Ticket ticket = tickets.findById(event.ticketId()).orElse(null);
        if (ticket == null) {
            log.warn("Ticket {} not found, no notification sent", event.ticketId());
            return 0;
        }
        String title = DISPLAY_ID_PREFIX + ticket.getTicketId() + " " + describe(event);
        String body = ticket.getTitle();
        List<User> recipients = recipientsFor(event, ticket);
        recipients.forEach(user -> notifyUser(user, title, body));
        return recipients.size();
    }

    /**
     * Sends one notification to one user's device.
     *
     * @param user  who receives it
     * @param title the short title
     * @param body  the message
     */
    public void notifyUser(User user, String title, String body) {
        boolean pushed = gateway.sendPush(user.getFcmToken(), title, body);
        log.debug("Notified user {} '{}' (push delivered: {})", user.getUserId(), title, pushed);
    }

    private List<User> recipientsFor(TicketEvent event, Ticket ticket) {
        List<User> recipients = new ArrayList<>();
        switch (event.newStatus()) {
            case ASSIGNED -> {
                addIfPresent(recipients, ticket.getAssignee());
                addIfPresent(recipients, ticket.getReporter());
            }
            case IN_PROGRESS, RESOLVED, REJECTED -> addIfPresent(recipients, ticket.getReporter());
            case REOPENED, CLOSED -> addIfPresent(recipients, ticket.getAssignee());
            case UNDER_REVIEW -> recipients.addAll(activeAdmins());
            case REPORTED -> {
                // a new ticket is announced by the AI step, not here
            }
        }
        return recipients;
    }

    private List<User> activeAdmins() {
        return users.findAll().stream()
                .filter(user -> user instanceof Admin && user.isActive())
                .toList();
    }

    private static void addIfPresent(List<User> recipients, User user) {
        if (user != null) {
            recipients.add(user);
        }
    }

    private static String describe(TicketEvent event) {
        return switch (event.newStatus()) {
            case REPORTED -> "reported";
            case UNDER_REVIEW -> "needs review";
            case ASSIGNED -> "assigned";
            case IN_PROGRESS -> "in progress";
            case RESOLVED -> "resolved";
            case CLOSED -> "closed";
            case REOPENED -> "reopened";
            case REJECTED -> "rejected";
        };
    }
}
