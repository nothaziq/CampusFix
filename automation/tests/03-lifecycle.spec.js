// Start, resolve, comments, rating boundaries, reopen, close, notifications (serial).
const { test, expect } = require('@playwright/test');
const { ADMIN, login, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, REPORTS } = require('./helpers');

test.describe.configure({ mode: 'serial' });

let admin, student, electrician, other, id;
const post = (request, token, action, data) => request.post(`/api/tickets/${id}/${action}`, { headers: auth(token), data });
const resolve = (request, token, note) => request.post(`/api/tickets/${id}/resolve`, { headers: auth(token), multipart: { note } });

test.beforeAll(async ({ request }) => {
    admin = await login(request, ADMIN.email, ADMIN.password);
    await isolateStaff(request, admin);
    electrician = await createStaff(request, admin, 'Electrical', 'Eli Electric');
    other = await createStaff(request, admin, 'Cleaning', 'Cora Cleaner');
    student = await registerStudent(request, 'Lifecycle Student');
    const res = await submitTicket(request, student.token, { title: 'Lights not working', description: 'The ceiling lights and the power socket switch are dead', category: 'ELECTRICAL' });
    id = (await res.json()).id;
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.status).toBe('ASSIGNED');
    expect(detail.assignee.id).toBe(electrician.id);
});

test('AT-27 [TC-STF-01] assigned ticket appears in the staff member\'s list', async ({ request }) => {
    const list = await (await request.get('/api/tickets', { headers: auth(electrician.token) })).json();
    expect(list.map((t) => t.id)).toContain(id);
});

test('AT-28 [TC-STF-02] resolving an ASSIGNED ticket is an invalid transition (409)', async ({ request }) => {
    const res = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'done' } });
    expect(res.status()).toBe(409);
});

test('AT-29 [TC-STF-03] a staff member who is not the assignee cannot start it (403)', async ({ request }) => {
    expect((await post(request, other.token, 'start')).status()).toBe(403);
});

test('AT-30 [TC-STF-04] the assignee starts work: IN_PROGRESS', async ({ request }) => {
    const res = await post(request, electrician.token, 'start');
    expect(res.status()).toBe(200);
    expect((await res.json()).status).toBe('IN_PROGRESS');
});

test('AT-31 [TC-STF-05] resolving without a note is refused (400)', async ({ request }) => {
    const res = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: ' ' } });
    expect(res.status()).toBe(400);
    expect((await res.json()).fieldErrors).toHaveProperty('note');
});

test('AT-32 [TC-STF-06] resolving with a note: RESOLVED with the note saved', async ({ request }) => {
    const res = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'Replaced the breaker' } });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body.status).toBe('RESOLVED');
    expect(body.resolutionNote).toBe('Replaced the breaker');
    expect(body.resolvedAt).toBeTruthy();
});

test('AT-33 [TC-CMT-01] reporter and assignee can comment; an empty comment is refused', async ({ request }) => {
    const fromStudent = await post(request, student.token, 'comments', { text: 'Is it fixed for good?' });
    expect([200, 201]).toContain(fromStudent.status());
    const fromStaff = await post(request, electrician.token, 'comments', { text: 'Yes, the breaker was replaced.' });
    expect([200, 201]).toContain(fromStaff.status());
    const empty = await post(request, student.token, 'comments', { text: '  ' });
    expect(empty.status()).toBe(400);
    const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
    expect(detail.comments.map((c) => c.text)).toEqual(expect.arrayContaining(['Is it fixed for good?', 'Yes, the breaker was replaced.']));
});

for (const rating of [0, 6]) {
    test(`AT-34 [TC-CNF-01] rating ${rating} is outside 1 to 5 and refused`, async ({ request }) => {
        const res = await post(request, student.token, 'confirm', { rating });
        expect(res.status()).toBe(400);
        expect((await res.json()).fieldErrors).toHaveProperty('rating');
    });
}

test('AT-35 [TC-CNF-02] reopen without a reason is refused', async ({ request }) => {
    const res = await post(request, student.token, 'reopen', { reason: '' });
    expect(res.status()).toBe(400);
    expect((await res.json()).fieldErrors).toHaveProperty('reason');
});

test('AT-36 [TC-CNF-03] staff cannot confirm the student\'s ticket', async ({ request }) => {
    const res = await post(request, electrician.token, 'confirm', { rating: 5 });
    expect(res.status()).toBe(403);
});

test('AT-37 [TC-CNF-04] reopen with a reason: REOPENED, and work can start again', async ({ request }) => {
    const reopen = await post(request, student.token, 'reopen', { reason: 'The light flickers again' });
    expect(reopen.status()).toBe(200);
    expect((await reopen.json()).status).toBe('REOPENED');
    const start = await post(request, electrician.token, 'start');
    expect(start.status()).toBe(200);
    expect((await start.json()).status).toBe('IN_PROGRESS');
});

test('AT-38 [TC-CNF-05] confirm with rating 5 (upper boundary): CLOSED', async ({ request }) => {
    const res = await resolve(request, electrician.token, 'Fixed the wiring for good');
    expect(res.status()).toBe(200);
    const confirm = await post(request, student.token, 'confirm', { rating: 5 });
    expect(confirm.status()).toBe(200);
    const body = await confirm.json();
    expect(body.status).toBe('CLOSED');
    expect(body.rating).toBe(5);
});

test('AT-39 [TC-CNF-06] a CLOSED ticket cannot be reopened or confirmed again (409)', async ({ request }) => {
    const reopen = await post(request, student.token, 'reopen', { reason: 'Trying again' });
    expect(reopen.status()).toBe(409);
    const confirm = await post(request, student.token, 'confirm', { rating: 4 });
    expect(confirm.status()).toBe(409);
});

test('AT-40 [TC-NOT-01] the student and the staff member were notified', async ({ request }) => {
    const studentNotes = await (await request.get('/api/notifications', { headers: auth(student.token) })).json();
    const staffNotes = await (await request.get('/api/notifications', { headers: auth(electrician.token) })).json();
    expect(studentNotes.some((n) => n.ticketId === id)).toBe(true);
    expect(staffNotes.some((n) => n.ticketId === id)).toBe(true);
});