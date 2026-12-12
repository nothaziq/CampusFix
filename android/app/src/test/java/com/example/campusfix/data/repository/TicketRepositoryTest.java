package com.example.campusfix.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.campusfix.data.model.TicketSummary;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.TicketApiService;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Timeout;
import org.junit.Before;
import org.junit.Test;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketRepositoryTest {

    private static final String FALLBACK = "Could not load";
    private static final String NETWORK = "No connection";

    private final List<ApiResult<List<TicketSummary>>> seen = new ArrayList<>();
    private final String[] requestedStatus = new String[1];

    private Response<List<TicketSummary>> answer;
    private Throwable failure;
    private TicketRepository repository;

    /** A call that answers immediately with whatever the test prepared. */
    private class FakeCall implements Call<List<TicketSummary>> {
        @Override
        public void enqueue(Callback<List<TicketSummary>> callback) {
            if (failure != null) {
                callback.onFailure(this, failure);
            } else {
                callback.onResponse(this, answer);
            }
        }

        @Override public Response<List<TicketSummary>> execute() {
            throw new UnsupportedOperationException();
        }
        @Override public boolean isExecuted() { return false; }
        @Override public void cancel() { }
        @Override public boolean isCanceled() { return false; }
        @Override public Call<List<TicketSummary>> clone() { return this; }
        @Override public Request request() { throw new UnsupportedOperationException(); }
        @Override public Timeout timeout() { return Timeout.NONE; }
    }

    @Before
    public void setUp() {
        // The api has several methods now, so a lambda no longer works.
        // This fake answers every call with a FakeCall and records the status
        // argument. Only the list endpoint is used by these tests.
        TicketApiService api = (TicketApiService) Proxy.newProxyInstance(
                TicketApiService.class.getClassLoader(),
                new Class<?>[] {TicketApiService.class},
                (proxy, method, args) -> {
                    requestedStatus[0] = (args != null && args.length > 0
                            && args[0] instanceof String) ? (String) args[0] : null;
                    return new FakeCall();
                });
        repository = new TicketRepository(api, FALLBACK, NETWORK);
    }

    private static TicketSummary ticket() {
        return new TicketSummary(10L, "CF-10", "Leaking tap", "ASSIGNED",
                "PLUMBING", "MEDIUM", null, "2026-12-08T09:30:00Z");
    }

    @Test
    public void loadTickets_success_reportsLoadingThenTheTickets() {
        answer = Response.success(List.of(ticket()));

        repository.loadTickets(null, seen::add);

        assertEquals(2, seen.size());
        assertTrue(seen.get(0).isLoading());
        assertTrue(seen.get(1).isSuccess());
        assertEquals(1, seen.get(1).getData().size());
        assertEquals("CF-10", seen.get(1).getData().get(0).getDisplayId());
    }

    @Test
    public void loadTickets_withStatus_passesTheFilterToTheApi() {
        answer = Response.success(List.of());

        repository.loadTickets("ASSIGNED", seen::add);

        assertEquals("ASSIGNED", requestedStatus[0]);
    }

    @Test
    public void loadTickets_withoutStatus_asksForAllTickets() {
        answer = Response.success(List.of());

        repository.loadTickets(null, seen::add);

        assertNull(requestedStatus[0]);
    }

    @Test
    public void loadTickets_serverError_reportsTheBackendMessage() {
        answer = Response.error(403, ResponseBody.create(
                "{\"status\":403,\"message\":\"Not allowed\"}",
                MediaType.parse("application/json")));

        repository.loadTickets(null, seen::add);

        assertTrue(seen.get(1).isError());
        assertEquals("Not allowed", seen.get(1).getMessage());
    }

    @Test
    public void loadTickets_noConnection_reportsTheNetworkMessage() {
        failure = new java.io.IOException("unreachable");

        repository.loadTickets(null, seen::add);

        assertTrue(seen.get(1).isError());
        assertEquals(NETWORK, seen.get(1).getMessage());
    }
}