package com.campusfix.api;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfix.control.AttachmentController;
import com.campusfix.dto.AttachmentFile;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public class AttachmentApiTest {

    private AttachmentController attachments;
    private AttachmentApi api;

    @Before
    public void setUp() {
        attachments = mock(AttachmentController.class);
        api = new AttachmentApi(attachments);
    }

    @Test
    public void get_returnsTheImageWithItsContentType() {
        byte[] bytes = {1, 2, 3};
        when(attachments.load(7L, 5L)).thenReturn(new AttachmentFile("image/jpeg", bytes));

        ResponseEntity<byte[]> response = api.get(7L, 5L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.IMAGE_JPEG, response.getHeaders().getContentType());
        assertArrayEquals(bytes, response.getBody());
    }
}