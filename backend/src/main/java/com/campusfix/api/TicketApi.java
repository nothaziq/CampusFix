package com.campusfix.api;

import com.campusfix.control.TicketController;
import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.Category;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST layer for tickets. The signed-in user always comes from the token.
 * All logic lives in TicketController.
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketApi {

    private final TicketController tickets;

    public TicketApi(TicketController tickets) {
        this.tickets = tickets;
    }

    /** Lists the tickets the caller may see, optionally only those in one status. */
    @GetMapping
    public List<TicketSummary> list(@AuthenticationPrincipal Long userId,
                                    @RequestParam(name = "status", required = false)
                                    TicketStatus status) {
        return tickets.listTickets(userId, status);
    }

    /** Shows one ticket to someone who is allowed to see it. */
    @GetMapping("/{id}")
    public TicketDetail get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return tickets.getTicket(userId, id);
    }

    /** Reports a new issue from a form and answers 201. */
    @PostMapping
    public ResponseEntity<TicketCreated> create(
            @AuthenticationPrincipal Long userId,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "description", required = false) String description,
            @RequestParam(name = "building", required = false) String building,
            @RequestParam(name = "floor", required = false) String floor,
            @RequestParam(name = "room", required = false) String room,
            @RequestParam(name = "category", required = false) Category category) {
        SubmitTicketRequest request = new SubmitTicketRequest(
                title, description, building, floor, room, category);
        return ResponseEntity.status(HttpStatus.CREATED).body(tickets.submitTicket(userId, request));
    }
}