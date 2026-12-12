package com.campusfix.repository;

import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes tickets. Spring generates the code from the method names. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /** All tickets reported by one student. */
    List<Ticket> findByReporterUserId(Long reporterId);

    /** All tickets assigned to one staff member. */
    List<Ticket> findByAssigneeUserId(Long assigneeId);

    /** The ticket that owns the given attachment. */
    Optional<Ticket> findByAttachmentsAttachmentId(Long attachmentId);

    /** How many of a staff member's tickets are in any of the given statuses. */
    long countByAssigneeUserIdAndStatusIn(Long assigneeId, Collection<TicketStatus> statuses);

    /** All tickets in one status, for example RESOLVED for the auto-close job. */
    List<Ticket> findByStatus(TicketStatus status);
}
