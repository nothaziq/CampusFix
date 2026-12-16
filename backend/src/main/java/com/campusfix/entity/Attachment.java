package com.campusfix.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import java.time.LocalDateTime;

/** Photo attached to a ticket as evidence. The picture itself is kept in the database. */
@Entity
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long attachmentId;

    private String fileType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttachmentKind kind = AttachmentKind.REPORT;

    private LocalDateTime uploadedAt = LocalDateTime.now();

    /** The bytes; loaded only when someone downloads the photo. */
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_id", nullable = false)
    private AttachmentData data;

    /** Needed by JPA to load an attachment from the database; not for application code. */
    protected Attachment() {
    }

    /**
     * Creates an attachment that holds a photo.
     *
     * @param fileType the photo's MIME type, for example "image/jpeg"
     * @param kind whether the student or the staff member added it
     * @param content the photo's bytes
     */
    public Attachment(String fileType, AttachmentKind kind, byte[] content) {
        this.fileType = fileType;
        this.kind = kind;
        this.data = new AttachmentData(content);
    }

    /** @return the database id, or null until the attachment has been saved */
    public Long getAttachmentId() { return attachmentId; }

    /** @return the photo's MIME type, for example "image/png" */
    public String getFileType() { return fileType; }

    /** @return whether this is report evidence or proof of the repair */
    public AttachmentKind getKind() { return kind; }

    /** @return when the attachment was created */
    public LocalDateTime getUploadedAt() { return uploadedAt; }

    /** @return the photo's bytes; this reads them from the database the first time */
    public byte[] getContent() { return data.getContent(); }
}