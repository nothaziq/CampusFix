package com.campusfix.control;

import com.campusfix.dto.AnalyticsReport;
import com.campusfix.dto.CreateStaffRequest;
import com.campusfix.dto.StaffSummary;
import com.campusfix.entity.Department;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin-only operations on tickets in the review queue. */
@Service
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final TicketRepository tickets;
    private final UserRepository users;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final TicketEventPublisher events;
    private final DepartmentRepository departments;
    private final PasswordHasher passwordHasher;
    private final AnalyticsCalculator calculator = new AnalyticsCalculator();

    /**
     * @param tickets        where tickets are loaded and saved
     * @param users          where users are looked up and saved
     * @param events         tells listeners about each status change after it is saved
     * @param departments    where departments are looked up and created
     * @param passwordHasher hashes the first password of new staff accounts
     */
    public AdminController(TicketRepository tickets, UserRepository users,
                           TicketEventPublisher events, DepartmentRepository departments,
                           PasswordHasher passwordHasher) {
        this.tickets = tickets;
        this.users = users;
        this.events = events;
        this.departments = departments;
        this.passwordHasher = passwordHasher;
    }

    /**
     * Assigns a ticket from the review queue to a staff member, both given by id.
     *
     * @param ticketId the ticket to assign
     * @param staffId  the staff member who will work on it
     * @throws ValidationException if no staff id is given
     * @throws NotFoundException if the ticket or the staff member does not exist
     */
    @Transactional
    public void assignTicket(Long ticketId, Long staffId) {
        if (staffId == null) {
            throw new ValidationException("staffId", "Choose a staff member");
        }
        Ticket ticket = requireTicket(ticketId);
        assignTicket(ticket, requireStaff(staffId));
        tickets.save(ticket);
        events.publishPending(ticket);
    }

    /**
     * Moves a reviewed ticket to ASSIGNED and sets its assignee.
     *
     * <p>Precondition: the staff member exists and is available.
     *
     * @throws ValidationException if the staff member is missing or not available
     */
    public void assignTicket(Ticket ticket, Staff staff) {
        if (staff == null || !staff.isAvailable()) {
            throw new ValidationException("staffId", "This staff member is not available");
        }
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.assignTo(staff);
        log.info("Ticket assigned by admin");
    }

    /**
     * Rejects a ticket from the review queue, given by id.
     *
     * @param ticketId the ticket to reject
     * @param reason   why it is rejected; must not be blank
     * @throws ValidationException if the reason is blank
     * @throws NotFoundException if the ticket does not exist
     */
    @Transactional
    public void rejectTicket(Long ticketId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("reason", "A rejection reason is required");
        }
        Ticket ticket = requireTicket(ticketId);
        rejectTicket(ticket, reason);
        tickets.save(ticket);
        events.publishPending(ticket);
    }

    /**
     * Rejects a ticket from the review queue.
     *
     * <p>Precondition: ticket is not null and is UNDER_REVIEW; reason is not blank.
     * <p>Postcondition: ticket status is REJECTED and the reason is stored on it.
     *
     * @throws IllegalArgumentException if the ticket is null or the reason is blank
     */
    public void rejectTicket(Ticket ticket, String reason) {
        if (ticket == null) {
            throw new IllegalArgumentException("Ticket is required");
        }
        ticket.reject(reason);
        if (ticket.getStatus() != TicketStatus.REJECTED) {
            throw new IllegalStateException("Postcondition failed: ticket is not REJECTED");
        }
        log.info("Ticket {} rejected by admin", ticket.getTicketId());
    }

    /**
     * Builds the analytics figures over every ticket: counts by status and category, and
     * the average resolution time per department.
     *
     * @return the analytics report
     */
    @Transactional(readOnly = true)
    public AnalyticsReport getAnalytics() {
        List<Ticket> all = tickets.findAll();
        return new AnalyticsReport(all.size(),
                calculator.countByStatus(all),
                calculator.countByCategory(all),
                calculator.averageResolutionHoursByDepartment(all));
    }

    /**
     * Creates a staff account through {@link UserFactory} and puts it in its department.
     * The department is created the first time a staff member joins it.
     *
     * <p>Precondition: all fields are filled in, the password has at least 8 characters,
     * the email is not taken and the department is one routing knows.
     *
     * @param request the new staff member's details
     * @return the saved staff member
     * @throws ValidationException if a field is missing or not acceptable
     */
    @Transactional
    public StaffSummary createStaff(CreateStaffRequest request) {
        requireText("fullName", request.fullName(), "Full name is required");
        requireText("employeeId", request.employeeId(), "Employee ID is required");
        String email = request.email() == null ? "" : request.email().trim().toLowerCase(Locale.ROOT);
        requireText("email", email, "Email is required");
        if (request.password() == null || request.password().length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("password",
                    "Use at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (users.existsByEmail(email)) {
            throw new ValidationException("email", "This email is already registered");
        }
        Department department = findOrCreateDepartment(request.department());
        NewUserData data = new NewUserData(request.fullName().trim(), email,
                passwordHasher.hash(request.password()), null, null, 0,
                request.employeeId().trim(), request.specialization(), 0);
        Staff staff = (Staff) UserFactory.create(Role.STAFF, data);
        department.addStaff(staff);
        Staff saved = (Staff) users.save(staff);
        log.info("Admin created staff {} in {}", saved.getUserId(), department.getName());
        return toStaffSummary(saved);
    }

    /**
     * Deactivates an account so it can no longer log in. A deactivated staff member is
     * also marked unavailable, so routing and the assign picker skip them.
     *
     * @param adminId the admin doing it, taken from the token
     * @param userId  the account to deactivate
     * @throws ValidationException if an admin tries to deactivate their own account
     * @throws NotFoundException if there is no such user
     */
    @Transactional
    public void deactivateUser(Long adminId, Long userId) {
        if (Objects.equals(adminId, userId)) {
            throw new ValidationException("userId", "You cannot deactivate your own account");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.deactivate();
        if (user instanceof Staff staff) {
            staff.setAvailable(false);
        }
        users.save(user);
        log.info("Admin {} deactivated user {}", adminId, userId);
    }

    /**
     * Lists every staff member, available ones first, then by name.
     *
     * @return the staff members
     */
    @Transactional(readOnly = true)
    public List<StaffSummary> listStaff() {
        return users.findAll().stream()
                .filter(Staff.class::isInstance)
                .map(Staff.class::cast)
                .sorted(Comparator.comparing(Staff::isAvailable).reversed()
                        .thenComparing(Staff::getFullName))
                .map(AdminController::toStaffSummary)
                .toList();
    }

    private Department findOrCreateDepartment(String name) {
        String known = RoutingController.departmentNames().stream()
                .filter(candidate -> candidate.equalsIgnoreCase(name == null ? "" : name.trim()))
                .findFirst()
                .orElseThrow(() -> new ValidationException("department",
                        "Choose one of " + RoutingController.departmentNames()));
        return departments.findByNameIgnoreCase(known)
                .orElseGet(() -> departments.save(new Department(known, null)));
    }

    private static void requireText(String field, String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, message);
        }
    }

    private static StaffSummary toStaffSummary(Staff staff) {
        Department department = staff.getDepartment();
        return new StaffSummary(staff.getUserId(), staff.getFullName(), staff.getEmail(),
                staff.getEmployeeId(), department == null ? null : department.getName(),
                staff.isAvailable(), staff.isActive());
    }

    private Ticket requireTicket(Long ticketId) {
        return tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    private Staff requireStaff(Long staffId) {
        User user = users.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Staff member not found"));
        if (!(user instanceof Staff staff)) {
            throw new NotFoundException("Staff member not found");
        }
        return staff;
    }
}
