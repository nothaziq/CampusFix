package com.campusfix.api;

import com.campusfix.control.AdminController;
import com.campusfix.control.AnalyticsCsvExporter;
import com.campusfix.control.TicketController;
import com.campusfix.dto.AnalyticsReport;
import com.campusfix.dto.AssignRequest;
import com.campusfix.dto.CreateStaffRequest;
import com.campusfix.dto.RejectRequest;
import com.campusfix.dto.StaffSummary;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.TicketStatus;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

    private static final Logger log = LoggerFactory.getLogger(AdminApi.class);
    private static final MediaType TEXT_CSV = MediaType.parseMediaType("text/csv");

    private final AdminController admin;
    private final TicketController ticketController;
    private final AnalyticsCsvExporter csvExporter;

    /**
     * @param admin            the admin operations and analytics
     * @param ticketController loads the ticket detail returned after a change
     * @param csvExporter      writes and saves the analytics CSV
     */
    public AdminApi(AdminController admin, TicketController ticketController,
                    AnalyticsCsvExporter csvExporter) {
        this.admin = admin;
        this.ticketController = ticketController;
        this.csvExporter = csvExporter;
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

    /**
     * Downloads the analytics report as a CSV file and keeps a copy on the server. If the
     * copy cannot be saved, the download still works and the problem is logged.
     */
    @GetMapping("/analytics/export")
    public ResponseEntity<String> exportAnalytics() {
        String csv = csvExporter.toCsv(admin.getAnalytics());
        try {
            csvExporter.save(csv, LocalDateTime.now());
        } catch (IOException ex) {
            log.error("Could not save the analytics export on the server", ex);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"analytics.csv\"")
                .contentType(TEXT_CSV)
                .body(csv);
    }

    /** Creates a staff account and answers 201 with it. */
    @PostMapping("/users")
    public ResponseEntity<StaffSummary> createStaff(@RequestBody CreateStaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admin.createStaff(request));
    }

    /** Deactivates an account and answers 204. */
    @PatchMapping("/users/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@AuthenticationPrincipal Long adminId,
                                           @PathVariable Long id) {
        admin.deactivateUser(adminId, id);
        return ResponseEntity.noContent().build();
    }

    /** Lists staff members, available ones first, for the Users screen and assign picker. */
    @GetMapping("/staff")
    public List<StaffSummary> staff() {
        return admin.listStaff();
    }
}
