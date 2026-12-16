package com.example.campusfix.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

public class TicketDetailAttachmentsTest {

    private static TicketDetail parse(String json) {
        return new Gson().fromJson(json, TicketDetail.class);
    }

    @Test
    public void getAttachment_matchingKind_returnsThatAttachment() {
        TicketDetail ticket = parse("{\"attachments\":["
                + "{\"id\":7,\"fileType\":\"image/jpeg\",\"kind\":\"REPORT\"},"
                + "{\"id\":9,\"fileType\":\"image/png\",\"kind\":\"RESOLUTION\"}]}");

        assertEquals(9L, ticket.getAttachment("RESOLUTION").getId());
    }

    @Test
    public void getAttachment_noMatchingKind_returnsNull() {
        TicketDetail ticket = parse("{\"attachments\":[{\"id\":7,\"kind\":\"REPORT\"}]}");

        assertNull(ticket.getAttachment("RESOLUTION"));
    }

    @Test
    public void getAttachments_missingFromJson_isEmpty() {
        TicketDetail ticket = parse("{}");

        assertTrue(ticket.getAttachments().isEmpty());
        assertNull(ticket.getAttachment("REPORT"));
    }
}