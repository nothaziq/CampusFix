package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

/** Photo or file attached to a ticket as evidence. */
@Entity
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long attachmentId;

    /** Name of the file inside the attachments folder (never a public URL). */
    @Column(nullable = false)
    private String fileUrl;

    private String fileType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttachmentKind kind = AttachmentKind.REPORT;

    private LocalDateTime uploadedAt = LocalDateTime.now();

    /** Needed by JPA to load an attachment from the database; not for application code. */
    protected Attachment() {
    }

    /**
     * Creates an attachment for a photo that is already stored on disk.
     *
     * @param fileUrl the name of the stored file inside the attachments folder
     * @param fileType the photo's MIME type, for example "image/jpeg"
     * @param kind whether the student or the staff member added it
     */
    public Attachment(String fileUrl, String fileType, AttachmentKind kind) {
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.kind = kind;
    }

    /** @return the database id, or null until the attachment has been saved */
    public Long getAttachmentId() { return attachmentId; }

    /** @return the name of the stored file; the app downloads it by attachment id instead */
    public String getUrl() { return fileUrl; }

    /** @return the photo's MIME type, for example "image/png" */
    public String getFileType() { return fileType; }

    /** @return whether this is report evidence or proof of the repair */
    public AttachmentKind getKind() { return kind; }

    /** @return when the attachment was created */
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}