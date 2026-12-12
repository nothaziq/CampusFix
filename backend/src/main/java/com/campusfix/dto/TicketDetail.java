package com.campusfix.dto;

import java.util.List;

/** Everything the ticket detail screen shows. Dates and enums are sent as text. */
public record TicketDetail(
        Long id,
        String displayId,
        String title,
        String description,
        String status,
        String category,
        String priority,
        LocationInfo location,
        String createdAt,
        String resolvedAt,
        Integer rating,
        String resolutionNote,
        String rejectionReason,
        UserRef reporter,
        UserRef assignee,
        List<TimelineEntry> timeline,
        List<AttachmentView> attachments) {
}