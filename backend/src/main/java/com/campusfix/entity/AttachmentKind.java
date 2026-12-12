package com.campusfix.entity;

/** Why a photo is attached to a ticket. */
public enum AttachmentKind {
    /** Evidence sent by the student who reported the issue. */
    REPORT,
    /** Proof of work sent by the staff member who fixed it. */
    RESOLUTION
}