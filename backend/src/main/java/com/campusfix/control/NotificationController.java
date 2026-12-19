package com.campusfix.control;

import com.campusfix.dto.NotificationView;
import com.campusfix.entity.Admin;
import com.campusfix.entity.Notification;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEvent;
import com.campusfix.event.TicketListener;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.gateway.NotificationGateway;
import com.campusfix.repository.NotificationRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final NotificationRepository notifications;

    /**
     * @param tickets       where the changed ticket is loaded
     * @param users         where admins are found for review notifications
     * @param gateway       sends the push notifications
     * @param notifications where each notification is stored for the in-app list
     */
    public NotificationController(TicketRepository tickets, UserRepository users,
                                  NotificationGateway gateway,
                                  NotificationRepository notifications) {
        this.tickets = tickets;
        this.users = users;
        this.gateway = gateway;
        this.notifications = notifications;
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
        recipients.forEach(user -> notifyUser(user, ticket.getTicketId(), title, body));
        return recipients.size();
    }

    /**
     * Stores one notification for one user and sends it to their device. It is stored first,
     * so the in-app list has it even when the push fails or FCM is not set up.
     *
     * @param user     who receives it
     * @param ticketId the ticket it is about; may be null
     * @param title    the short title
     * @param body     the message
     */
    public void notifyUser(User user, Long ticketId, String title, String body) {
        notifications.save(new Notification(user, ticketId, title, body));
        boolean pushed = gateway.sendPush(user.getFcmToken(), title, body);
        log.debug("Notified user {} '{}' (push delivered: {})", user.getUserId(), title, pushed);
    }

    /**
     * Lists one user's notifications, newest first.
     *
     * @param userId the signed-in user, taken from the token
     * @return the notifications
     */
    @Transactional(readOnly = true)
    public List<NotificationView> getUserNotifications(Long userId) {
        return notifications.findByRecipientUserIdOrderBySentAtDesc(userId).stream()
                .map(NotificationController::toView)
                .toList();
    }

    /**
     * Saves the push token of the user's phone, so pushes reach it. A new token replaces the
     * old one; the app sends it after every login.
     *
     * @param userId the signed-in user, taken from the token
     * @param token  the Firebase device token
     * @throws ValidationException if the token is blank
     * @throws NotFoundException if the user does not exist
     */
    @Transactional
    public void registerDeviceToken(Long userId, String token) {
        if (token == null || token.isBlank()) {
            throw new ValidationException("token", "A device token is required");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        String cleaned = token.trim();
        for (User other : users.findByFcmToken(cleaned)) {
            if (!userId.equals(other.getUserId())) {
                other.setFcmToken(null);
                users.save(other);
            }
        }
        user.setFcmToken(cleaned);
        users.save(user);
        log.info("Device token registered for user {}", userId);
    }

    /**
     * Forgets the push token of a user, so a phone that logged out gets no more pushes.
     *
     * @param userId the signed-in user, taken from the token
     * @throws NotFoundException if the user does not exist
     */
    @Transactional
    public void clearDeviceToken(Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setFcmToken(null);
        users.save(user);
        log.info("Device token removed for user {}", userId);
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

    private static NotificationView toView(Notification notification) {
        return new NotificationView(notification.getNotificationId(), notification.getTicketId(),
                notification.getTitle(), notification.getMessage(), notification.isRead(),
                toIso(notification.getSentAt()));
    }

    private static String toIso(LocalDateTime time) {
        return time == null ? null : time.atZone(ZoneId.systemDefault()).toInstant().toString();
    }
}
