package com.campusfix.api;

import com.campusfix.control.AttachmentController;
import com.campusfix.dto.AttachmentFile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves ticket photos. There are no public URLs: the caller must send a valid token
 * and be allowed to see the photo's ticket.
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentApi {

    private final AttachmentController attachments;

    public AttachmentApi(AttachmentController attachments) {
        this.attachments = attachments;
    }

    /** Returns the photo's bytes with its image type. */
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> get(@AuthenticationPrincipal Long userId,
                                      @PathVariable Long id) {
        AttachmentFile file = attachments.load(userId, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }
}