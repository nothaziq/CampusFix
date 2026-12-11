package com.campusfix.api;

import com.campusfix.control.AdminController;
import com.campusfix.control.TicketController;
import com.campusfix.dto.AnalyticsReport;
import com.campusfix.dto.AssignRequest;
import com.campusfix.dto.RejectRequest;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST layer for the admin review queue. Only admins reach it (see SecurityConfig).
 * All logic lives in AdminController and TicketController.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminApi {

    private final AdminController admin;
    private final TicketController ticketController;

    public AdminApi(AdminController admin, TicketController ticketController) {
        this.admin = admin;
        this.ticketController = ticketController;
    }

    /** Lists tickets waiting for an admin decision (status UNDER_REVIEW). */
    @GetMapping("/review-queue")
    public List<TicketSummary> reviewQueue(@AuthenticationPrincipal Long adminId) {
        return ticketController.listTickets(adminId, TicketStatus.UNDER_REVIEW);
    }

    /** Assigns a ticket to a staff member and answers with the updated ticket. */
    @PostMapping("/tickets/{id}/assign")
    public TicketDetail assign(@AuthenticationPrincipal Long adminId, @PathVariable Long id,
                               @RequestBody AssignRequest request) {
        admin.assignTicket(id, request.staffId());
        return ticketController.getTicket(adminId, id);
    }

    /** Rejects a ticket with a reason and answers with the updated ticket. */
    @PostMapping("/tickets/{id}/reject")
    public TicketDetail reject(@AuthenticationPrincipal Long adminId, @PathVariable Long id,
                               @RequestBody RejectRequest request) {
        admin.rejectTicket(id, request.reason());
        return ticketController.getTicket(adminId, id);
    }

    /** Counts by status and category and average resolution time per department. */
    @GetMapping("/analytics")
    public AnalyticsReport analytics() {
        return admin.getAnalytics();
    }
}
