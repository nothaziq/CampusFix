package com.campusfix.event;

import com.campusfix.entity.Ticket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Subject in the Observer pattern: keeps the list of listeners and tells each of them about
 * every ticket event. Spring passes in every {@link TicketListener} bean at start-up.
 */
@Component
public class TicketEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TicketEventPublisher.class);

    /** Copy-on-write so the scheduler thread and request threads can publish safely. */
    private final List<TicketListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * @param initialListeners the listeners known at start-up; may be empty
     */
    public TicketEventPublisher(List<TicketListener> initialListeners) {
        listeners.addAll(initialListeners);
    }

    /**
     * Adds a listener.
     *
     * @param listener the listener to add; must not be null
     */
    public void subscribe(TicketListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener must not be null");
        }
        listeners.add(listener);
    }

    /**
     * Sends one event to every listener. A failing listener is logged and skipped, so one
     * broken listener (for example push notifications) cannot stop the others.
     *
     * @param event the event to send
     */
    public void publish(TicketEvent event) {
        for (TicketListener listener : listeners) {
            try {
                listener.onStatusChanged(event);
            } catch (RuntimeException ex) {
                log.error("Listener {} failed for ticket {}", listener.getClass().getSimpleName(),
                        event.ticketId(), ex);
            }
        }
    }

    /**
     * Publishes every status change the ticket has recorded since the last call.
     * Call it after the ticket is saved, so listeners never hear about a change that
     * was rolled back.
     *
     * @param ticket the ticket whose changes are sent
     */
    public void publishPending(Ticket ticket) {
        ticket.drainEvents().forEach(this::publish);
    }
}
