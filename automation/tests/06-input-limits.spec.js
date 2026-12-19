// Database column limits, malformed JSON, unknown enum values, data integrity after a failure.
// A value above a column limit must give 400, never a 500 from the database.
const { test, expect } = require('@playwright/test');
const { ADMIN, login, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, REPORTS } = require('./helpers');

let admin, student, electrician, id;
const post = (request, token, action, data) => request.post(`/api/tickets/${id}/${action}`, { headers: auth(token), data });

test.beforeAll(async ({ request }) => {
    admin = await login(request, ADMIN.email, ADMIN.password);
    await isolateStaff(request, admin);
    electrician = await createStaff(request, admin, 'Electrical', 'Limit Electrician');
    student = await registerStudent(request, 'Limits Student');
    const res = await submitTicket(request, student.token, REPORTS.electrical);
    id = (await res.json()).id;
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.status).toBe('ASSIGNED');
    const start = await post(request, electrician.token, 'start');
    expect(start.status()).toBe(200);
});

test('AT-51 [TC-VAL-01] comment of 1000 characters is accepted (boundary)', async ({ request }) => {
    const res = await post(request, student.token, 'comments', { text: 'C'.repeat(1000) });
    expect([200, 201]).toContain(res.status());
});

test('AT-52 [TC-VAL-02] comment of 1001 characters gives 400, not 500', async ({ request }) => {
    const res = await post(request, student.token, 'comments', { text: 'C'.repeat(1001) });
    expect(res.status()).toBe(400);
});

test('AT-53 [TC-VAL-03] building name of 256 characters gives 400, not 500', async ({ request }) => {
    const res = await submitTicket(request, student.token, { building: 'B'.repeat(256) });
    expect(res.status()).toBe(400);
});

test('AT-54 [TC-VAL-04] resolution note of 1001 characters gives 400, not 500', async ({ request }) => {
    const res = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'N'.repeat(1001) } });
    expect(res.status()).toBe(400);
});

test('AT-55 [TC-VAL-05] an unknown status filter gives 400, not 500', async ({ request }) => {
    const res = await request.get('/api/tickets?status=NOT_A_STATUS', { headers: auth(student.token) });
    expect(res.status()).toBe(400);
});

test('AT-56 [TC-VAL-06] malformed JSON in login gives 400, not 500', async ({ request }) => {
    const res = await request.post('/api/auth/login', { headers: { 'Content-Type': 'application/json' }, data: '{ this is not json' });
    expect(res.status()).toBe(400);
});

test('AT-57 [TC-VAL-07] a non-numeric rating gives 400, not 500', async ({ request }) => {
    const res = await post(request, student.token, 'confirm', { rating: 'five' });
    expect(res.status()).toBe(400);
});

test('AT-58 [TC-VAL-08] an unknown category value gives 400, not 500', async ({ request }) => {
    const res = await submitTicket(request, student.token, { category: 'NOT_A_CATEGORY' });
    expect(res.status()).toBe(400);
});

test('AT-59 [TC-REL-01] a request that fails on the server leaves the ticket unchanged', async ({ request }) => {
    // Send a resolve request that fails (note above the column limit), whatever status it gets.
    const failing = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'N'.repeat(1001) } });
    expect([400, 500]).toContain(failing.status());
    const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
    expect(detail.status).toBe('IN_PROGRESS');
    expect(detail.resolvedAt).toBeNull();
    expect(detail.resolutionNote).toBeNull();
    expect(detail.timeline.map((t) => t.status)).toEqual(['REPORTED', 'ASSIGNED', 'IN_PROGRESS']);
});

test('AT-60 [TC-VAL-09] rejection reason of 1001 characters gives 400, not 500', async ({ request }) => {
    const review = (await (await submitTicket(request, student.token, REPORTS.security)).json()).id;
    const detail = await waitForTriage(request, student.token, review);
    expect(detail.status).toBe('UNDER_REVIEW');
    const res = await request.post(`/api/admin/tickets/${review}/reject`, { headers: auth(admin), data: { reason: 'R'.repeat(1001) } });
    expect(res.status()).toBe(400);
});