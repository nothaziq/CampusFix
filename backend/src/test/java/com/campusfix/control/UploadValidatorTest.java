package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.campusfix.exception.ValidationException;
import org.junit.Test;

public class UploadValidatorTest {

    private final UploadValidator validator = new UploadValidator();

    @Test
    public void validate_jpeg_isAccepted() {
        validator.validate("image/jpeg", 1000);
    }

    @Test
    public void validate_png_isAccepted() {
        validator.validate("image/png", 1000);
    }

    @Test
    public void validate_pdf_isRejected() {
        assertRejected("application/pdf", 1000);
    }

    @Test
    public void validate_textFile_isRejected() {
        assertRejected("text/plain", 1000);
    }

    @Test
    public void validate_missingType_isRejected() {
        assertRejected(null, 1000);
    }

    @Test
    public void validate_exactlyMaxSize_isAccepted() {
        validator.validate("image/jpeg", UploadValidator.MAX_BYTES);
    }

    @Test
    public void validate_oneByteOverMax_isRejected() {
        assertRejected("image/jpeg", UploadValidator.MAX_BYTES + 1);
    }

    @Test
    public void validate_emptyFile_isRejected() {
        assertRejected("image/jpeg", 0);
    }

    @Test
    public void validate_oneByte_isAccepted() {
        validator.validate("image/jpeg", 1);
    }

    @Test
    public void validate_oneByteUnderMax_isAccepted() {
        validator.validate("image/jpeg", UploadValidator.MAX_BYTES - 1);
    }

    @Test
    public void validate_pngOneByteOverMax_isRejected() {
        assertRejected("image/png", UploadValidator.MAX_BYTES + 1);
    }

    @Test
    public void validate_negativeSize_isRejected() {
        assertRejected("image/png", -1);
    }

    @Test
    public void validate_uppercaseJpegType_isAccepted() {
        validator.validate("IMAGE/JPEG", 1000);
    }

    @Test
    public void validate_gifType_isRejected() {
        assertRejected("image/gif", 1000);
    }

    @Test
    public void validate_blankType_isRejected() {
        assertRejected("", 1000);
    }

    @Test
    public void validate_wrongTypeAndEmptyFile_isRejected() {
        assertRejected("application/pdf", 0);
    }

    private void assertRejected(String type, long size) {
        try {
            validator.validate(type, size);
            fail("Expected the upload to be rejected");
        } catch (ValidationException e) {
            assertEquals("image", e.getField());
        }
    }
}