package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

/**
 * The bytes of one photo. They live in their own table so that loading a ticket and listing
 * its attachments never reads the pictures.
 */
@Entity
public class AttachmentData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long dataId;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] content;

    /** Needed by JPA to load the data from the database; not for application code. */
    protected AttachmentData() {
    }

    /** @param content the photo's bytes */
    public AttachmentData(byte[] content) {
        this.content = content;
    }

    /** @return the photo's bytes */
    public byte[] getContent() {
        return content;
    }
}