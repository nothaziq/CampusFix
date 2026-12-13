package com.campusfix.control;

import com.campusfix.exception.ValidationException;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Checks that an uploaded photo is a JPEG or PNG of an acceptable size. */
@Component
public class UploadValidator {

    private static final long BYTES_PER_MEGABYTE = 1024L * 1024L;

    /** Largest photo accepted, in megabytes. */
    private static final int MAX_MEGABYTES = 5;

    /** Smallest photo accepted, in bytes: an empty file is not a photo. */
    private static final long MIN_BYTES = 1;

    /** Largest photo accepted, in bytes (5 MB). */
    public static final long MAX_BYTES = MAX_MEGABYTES * BYTES_PER_MEGABYTE;

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");

    /**
     * Rejects a photo that is not JPEG or PNG, is empty, or is larger than {@link #MAX_BYTES}.
     *
     * @param contentType the file's MIME type, may be null
     * @param sizeBytes the file size in bytes
     * @throws ValidationException (field "image") if the photo is not acceptable
     */
    public void validate(String contentType, long sizeBytes) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ValidationException("image", "Only JPEG and PNG photos are accepted");
        }
        if (sizeBytes < MIN_BYTES) {
            throw new ValidationException("image", "The photo is empty");
        }
        if (sizeBytes > MAX_BYTES) {
            throw new ValidationException("image",
                    "The photo must be " + MAX_MEGABYTES + " MB or smaller");
        }
    }
}