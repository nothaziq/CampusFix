package com.example.campusfix.data.model;

import java.util.List;
import import java.util.Collections;

/** The body of GET /api/tickets/{id}, as described in docs/api-contract.md. */
public class TicketDetail {

    private long id;
    private String displayId;
    private String title;
    private String description;
    private String status;
    private String category;
    private String priority;
    private TicketSummary.Location location;
    private String createdAt;
    private String resolvedAt;
    private Integer rating;
    private String resolutionNote;
    private String rejectionReason;
    private Person reporter;
    private Person assignee;
    private AiAnalysis aiAnalysis;
    private List<Attachment> attachments;
    private List<TimelineEntry> timeline;
    private List<Comment> comments;

    public long getId() { return id; }
    public String getDisplayId() { return displayId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public TicketSummary.Location getLocation() { return location; }
    public String getCreatedAt() { return createdAt; }
    public String getResolvedAt() { return resolvedAt; }
    public Integer getRating() { return rating; }
    public String getResolutionNote() { return resolutionNote; }
    public String getRejectionReason() { return rejectionReason; }
    public Person getReporter() { return reporter; }
    public Person getAssignee() { return assignee; }

    /** @return the AI's suggestion, or null while the ticket has not been analysed yet */
    public AiAnalysis getAiAnalysis() { return aiAnalysis; }

    /** @return the status changes, oldest first; never null */
    public List<TimelineEntry> getTimeline() {
        return timeline == null ? java.util.Collections.emptyList() : timeline;
    }

    /** @return the comments, oldest first; never null */
    public List<Comment> getComments() {
        return comments == null ? java.util.Collections.emptyList() : comments;
    }

    /** A person shown on a ticket: the reporter or the assignee. */
    public static class Person {
        private long id;
        private String fullName;

        public long getId() { return id; }
        public String getFullName() { return fullName; }
    }

    /** One step of the status timeline. */
    public static class TimelineEntry {
        private String status;
        private String changedAt;

        public String getStatus() { return status; }
        public String getChangedAt() { return changedAt; }
    }

    /** The AI's suggestion for the ticket. */
    public static class AiAnalysis {
        private String predictedCategory;
        private String predictedPriority;
        private double confidence;
        private String summary;

        public String getPredictedCategory() { return predictedCategory; }
        public String getPredictedPriority() { return predictedPriority; }
        public double getConfidence() { return confidence; }
        public String getSummary() { return summary; }
    }

    public List<Attachment> getAttachments() {
        return attachments == null ? Collections.emptyList() : attachments;
    }

    /** @return the first attachment of this kind ("REPORT" or "RESOLUTION"), or null */
    public Attachment getAttachment(String kind) {
        for (Attachment attachment : getAttachments()) {
            if (kind.equals(attachment.getKind())) {
                return attachment;
            }
        }
        return null;
    }

    /** One photo attached to the ticket; the image is fetched with its id. */
    public static class Attachment {
        private long id;
        private String fileType;
        private String kind;

        public long getId() { return id; }
        public String getFileType() { return fileType; }
        public String getKind() { return kind; }
    }
}