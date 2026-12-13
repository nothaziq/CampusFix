package com.campusfix.api;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.control.AttachmentController;
import com.campusfix.control.TicketController;
import com.campusfix.dto.CommentAuthor;
import com.campusfix.dto.CommentRequest;
import com.campusfix.dto.CommentView;
import com.campusfix.dto.ConfirmRequest;
import com.campusfix.dto.ReopenRequest;
import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.Category;
import com.campusfix.entity.TicketStatus;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

public class TicketApiTest {

    private TicketController tickets;
    private AttachmentController attachments;
    private TicketApi api;

    @Before
    public void setUp() {
        tickets = mock(TicketController.class);
        attachments = mock(AttachmentController.class);
        api = new TicketApi(tickets, attachments);
    }

    private TicketSummary summary() {
        return new TicketSummary(10L, "CF-10", "Leaking tap", "ASSIGNED",
                "PLUMBING", "MEDIUM", null, null);
    }

    private TicketDetail detail() {
        return new TicketDetail(10L, "CF-10", "Leaking tap", "Water drips", "ASSIGNED",
                "PLUMBING", "MEDIUM", null, null, null, null, null, null, null, null, null,
                List.of(), List.of(), List.of());
    }

    @Test
    public void list_withStatus_passesTheCallerAndTheFilterToTheController() {
        List<TicketSummary> rows = List.of(summary());
        when(tickets.listTickets(7L, TicketStatus.ASSIGNED)).thenReturn(rows);

        assertEquals(rows, api.list(7L, TicketStatus.ASSIGNED));
    }

    @Test
    public void list_withoutStatus_listsEverythingTheCallerMaySee() {
        List<TicketSummary> rows = List.of(summary());
        when(tickets.listTickets(7L, null)).thenReturn(rows);

        assertEquals(rows, api.list(7L, null));
    }

    @Test
    public void get_returnsTheDetailForTheCaller() {
        when(tickets.getTicket(7L, 10L)).thenReturn(detail());

        assertEquals(detail(), api.get(7L, 10L));
    }

    @Test
    public void create_validForm_answers201WithTheNewTicket() {
        SubmitTicketRequest expected = new SubmitTicketRequest("Leaking tap", "Water drips",
                "Block A", "2", "204", Category.PLUMBING);
        TicketCreated created = new TicketCreated(10L, "CF-10", "REPORTED");
        when(tickets.submitTicket(7L, expected)).thenReturn(created);

        ResponseEntity<TicketCreated> response = api.create(7L, "Leaking tap", "Water drips",
                "Block A", "2", "204", Category.PLUMBING, null);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(created, response.getBody());
    }

    @Test
    public void create_withPhoto_attachesThePhotoToTheNewTicket() {
        TicketCreated created = new TicketCreated(10L, "CF-10", "REPORTED");
        when(tickets.submitTicket(eq(7L), any(SubmitTicketRequest.class))).thenReturn(created);
        byte[] bytes = {1, 2, 3};
        MockMultipartFile photo = new MockMultipartFile("image", "leak.jpg", "image/jpeg", bytes);

        ResponseEntity<TicketCreated> response = api.create(7L, "Leaking tap", "Water drips",
                "Block A", "2", "204", Category.PLUMBING, photo);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(attachments).addReportPhoto(7L, 10L, "image/jpeg", bytes);
    }

    @Test
    public void start_passesTheCallerAndTicketToTheController() {
        when(tickets.startTicket(20L, 10L)).thenReturn(detail());

        assertEquals(detail(), api.start(20L, 10L));
    }

    @Test
    public void resolve_passesTheNoteToTheController() {
        when(tickets.resolveTicket(20L, 10L, "Replaced washer")).thenReturn(detail());

        assertEquals(detail(), api.resolve(20L, 10L, "Replaced washer", null));
    }

    @Test
    public void confirm_passesTheRatingToTheController() {
        when(tickets.confirmTicket(7L, 10L, 4)).thenReturn(detail());

        assertEquals(detail(), api.confirm(7L, 10L, new ConfirmRequest(4)));
    }

    @Test
    public void reopen_passesTheReasonToTheController() {
        when(tickets.reopenTicket(7L, 10L, "Still leaking")).thenReturn(detail());

        assertEquals(detail(), api.reopen(7L, 10L, new ReopenRequest("Still leaking")));
    }

    @Test
    public void create_afterSaving_startsTheAiAnalysisOfTheNewTicket() {
        AtomicReference<Long> analysed = new AtomicReference<>();
        TicketApi apiWithAi = new TicketApi(tickets, attachments, analysed::set);
        when(tickets.submitTicket(eq(7L), any(SubmitTicketRequest.class)))
                .thenReturn(new TicketCreated(10L, "CF-10", "REPORTED"));

        apiWithAi.create(7L, "Leaking tap", "Water drips", "Block A", "2", "204",
                Category.PLUMBING, null);

        assertEquals(Long.valueOf(10L), analysed.get());
    }

    @Test
    public void comment_text_answers201WithTheNewComment() {
        CommentView comment = new CommentView(5L, "Still dripping", "2026-12-13T10:00:00Z",
                new CommentAuthor(7L, "Ayesha Khan", "STUDENT"));
        when(tickets.addComment(7L, 10L, "Still dripping")).thenReturn(comment);

        ResponseEntity<CommentView> response =
                api.comment(7L, 10L, new CommentRequest("Still dripping"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(comment, response.getBody());
    }

    @Test
    public void resolve_withPhoto_attachesItAsTheResolutionPhoto() {
        byte[] bytes = {4, 5, 6};
        MockMultipartFile photo = new MockMultipartFile("image", "fixed.jpg", "image/jpeg", bytes);
        when(tickets.resolveTicket(20L, 10L, "Replaced washer")).thenReturn(detail());
        when(tickets.getTicket(20L, 10L)).thenReturn(detail());

        assertEquals(detail(), api.resolve(20L, 10L, "Replaced washer", photo));

        verify(attachments).checkUpload("image/jpeg", 3);
        verify(attachments).addResolutionPhoto(20L, 10L, "image/jpeg", bytes);
    }
}
