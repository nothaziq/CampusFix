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

    protected Attachment() {
    }

    public Attachment(String fileUrl, String fileType, AttachmentKind kind) {
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.kind = kind;
    }

    public Long getAttachmentId() { return attachmentId; }
    public String getUrl() { return fileUrl; }
    public String getFileType() { return fileType; }
    public AttachmentKind getKind() { return kind; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}