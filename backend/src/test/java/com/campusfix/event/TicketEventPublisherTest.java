package com.campusfix.event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.campusfix.entity.TicketStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class TicketEventPublisherTest {

    private final TicketEvent event = new TicketEvent(1L, TicketStatus.UNDER_REVIEW,
            TicketStatus.ASSIGNED, LocalDateTime.now());

    @Test
    public void publish_twoListeners_bothReceiveTheEvent() {
        List<TicketEvent> first = new ArrayList<>();
        List<TicketEvent> second = new ArrayList<>();
        TicketEventPublisher publisher = new TicketEventPublisher(List.of(first::add));
        publisher.subscribe(second::add);

        publisher.publish(event);

        assertEquals(1, first.size());
        assertSame(event, second.get(0));
    }

    @Test
    public void publish_failingListener_otherListenersStillReceiveTheEvent() {
        List<TicketEvent> received = new ArrayList<>();
        TicketListener broken = e -> {
            throw new IllegalStateException("push service down");
        };
        TicketEventPublisher publisher = new TicketEventPublisher(List.of(broken, received::add));

        publisher.publish(event);

        assertEquals(1, received.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void subscribe_nullListener_isRefused() {
        new TicketEventPublisher(List.of()).subscribe(null);
    }
}
