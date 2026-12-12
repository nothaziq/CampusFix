package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Category;
import com.campusfix.entity.Department;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;
import org.springframework.transaction.PlatformTransactionManager;

public class TicketAiWorkerTest {

    private static final long TICKET_ID = 5L;
    private static final long WAIT_SECONDS = 2;

    private TicketRepository tickets;
    private DepartmentRepository departments;
    private AIAnalysisController analysis;
    private TicketEventPublisher events;
    private TicketAiWorker worker;
    private Ticket ticket;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        departments = mock(DepartmentRepository.class);
        analysis = mock(AIAnalysisController.class);
        events = mock(TicketEventPublisher.class);
        worker = new TicketAiWorker(tickets, departments, analysis,
                new RoutingController(staff -> 0), events,
                mock(PlatformTransactionManager.class));
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        ticket = new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), Category.PLUMBING);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket));
    }

    @Test
    public void analyze_existingTicket_processesThenSavesThenPublishes() {
        worker.analyze(TICKET_ID);

        InOrder order = inOrder(analysis, tickets, events);
        order.verify(analysis).processTicket(ticket);
        order.verify(tickets).save(ticket);
        order.verify(events).publishPending(ticket);
    }

    @Test
    public void analyze_unknownTicket_doesNothing() {
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.empty());

        worker.analyze(TICKET_ID);

        verify(analysis, never()).processTicket(any(Ticket.class));
        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    public void analyze_processingFails_exceptionIsLoggedNotThrown() {
        doAnswer(call -> {
            throw new IllegalStateException("boom");
        }).when(analysis).processTicket(any(Ticket.class));

        worker.analyze(TICKET_ID);

        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    public void analyze_notConfident_isNotRouted() {
        when(analysis.processTicket(ticket)).thenReturn(false);

        worker.analyze(TICKET_ID);

        verify(departments, never()).findAll();
        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
    }

    @Test
    public void analyze_confidentAndStaffAvailable_ticketIsAssignedAndSaved() {
        Staff plumber = new Staff("Bilal", "bilal@example.edu", "hash", "E-1", "plumbing");
        Department plumbing = new Department("Plumbing", "plumbing@example.edu");
        plumbing.addStaff(plumber);
        when(departments.findAll()).thenReturn(List.of(plumbing));
        when(analysis.processTicket(ticket)).thenReturn(true);

        worker.analyze(TICKET_ID);

        assertEquals(TicketStatus.ASSIGNED, ticket.getStatus());
        assertSame(plumber, ticket.getAssignee());
        verify(tickets).save(ticket);
        verify(analysis, never()).fallbackToManual(any(Ticket.class));
    }

    @Test
    public void analyze_confidentButNobodyToRouteTo_fallsBackToManualReview() {
        when(departments.findAll()).thenReturn(
                List.of(new Department("Plumbing", "plumbing@example.edu")));
        when(analysis.processTicket(ticket)).thenReturn(true);

        worker.analyze(TICKET_ID);

        verify(analysis).fallbackToManual(ticket);
        verify(tickets).save(ticket);
    }

    @Test
    public void analyzeLater_runsTheAnalysisOnAnotherThread() throws InterruptedException {
        AtomicReference<String> threadName = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        doAnswer(call -> {
            threadName.set(Thread.currentThread().getName());
            done.countDown();
            return null;
        }).when(analysis).processTicket(any(Ticket.class));

        worker.analyzeLater(TICKET_ID);

        assertTrue(done.await(WAIT_SECONDS, TimeUnit.SECONDS));
        assertNotEquals(Thread.currentThread().getName(), threadName.get());
    }
}