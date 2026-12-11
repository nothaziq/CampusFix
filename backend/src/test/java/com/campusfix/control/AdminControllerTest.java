package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.exception.ValidationException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import org.junit.Test;
import org.mockito.Mockito;

public class AdminControllerTest {

    private final AdminController admin = new AdminController(
            Mockito.mock(TicketRepository.class), Mockito.mock(UserRepository.class));

    private Ticket underReviewTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Ticket ticket = new Ticket(student, "Flickering light", "Tube light flickers",
                new Location("Block A", "2", "204"), Category.ELECTRICAL);
        ticket.changeStatus(TicketStatus.UNDER_REVIEW);
        return ticket;
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectWithoutReasonIsRefused() {
        admin.rejectTicket(underReviewTicket(), "   ");
    }

    @Test
    public void assignTicket_unavailableStaff_isRefusedAndTicketStaysUnderReview() {
        Ticket ticket = underReviewTicket();
        Staff onLeave = new Staff("Bilal Ahmed", "bilal@example.edu", "hash",
                "E-31", "Electrical");
        onLeave.setAvailable(false);

        assertThrows(ValidationException.class, () -> admin.assignTicket(ticket, onLeave));

        assertEquals(TicketStatus.UNDER_REVIEW, ticket.getStatus());
        assertNull(ticket.getAssignee());
    }
}
