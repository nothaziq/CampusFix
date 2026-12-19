// Report validation, photos, length boundaries, AI routing and review queue, access rules.
const { test, expect } = require('@playwright/test');
const { adminLogin, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, PNG, REPORTS } = require('./helpers');

let admin, student, other, plumber;

test.beforeAll(async ({ request }) => {
    admin = await adminLogin(request);
    await isolateStaff(request, admin);
    plumber = await createStaff(request, admin, 'Plumbing', 'Pat Plumber');
    student = await registerStudent(request, 'Report Student');
    other = await registerStudent(request, 'Other Student');
});

test('AT-12 [TC-REP-01] a valid report is saved as REPORTED with a display id', async ({ request }) => {
    const res = await submitTicket(request, student.token, {});
    expect(res.status()).toBe(201);
    const body = await res.json();
    expect(body.status).toBe('REPORTED');
    expect(body.displayId).toMatch(/^CF-\d+$/);
});

for (const field of ['title', 'description', 'building']) {
    test(`AT-13 [TC-REP-02] a blank ${field} is refused with a field error`, async ({ request }) => {
        const res = await submitTicket(request, student.token, { [field]: '' });
        expect(res.status()).toBe(400);
        const body = await res.json();
        expect(body.error).toBe('VALIDATION_FAILED');
        expect(body.fieldErrors).toHaveProperty(field);
    });
}

test('AT-14 [TC-REP-03] a missing category is refused', async ({ request }) => {
    const res = await submitTicket(request, student.token, { category: undefined });
    expect(res.status()).toBe(400);
    expect((await res.json()).fieldErrors).toHaveProperty('category');
});

test('AT-15 [TC-REP-04] a PNG photo is stored and can be downloaded by the reporter', async ({ request }) => {
    const res = await submitTicket(request, student.token, {}, PNG);
    expect(res.status()).toBe(201);
    const { id } = await res.json();
    const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
    expect(detail.attachments).toHaveLength(1);
    expect(detail.attachments[0].kind).toBe('REPORT');
    const photo = await request.get(`/api/attachments/${detail.attachments[0].id}`, { headers: auth(student.token) });
    expect(photo.status()).toBe(200);
    expect(photo.headers()['content-type']).toContain('image/png');
});

test('AT-16 [TC-REP-05] a non-image file is refused and no ticket is created', async ({ request }) => {
    const fresh = await registerStudent(request, 'Photo Student');
    const notAnImage = { name: 'notes.txt', mimeType: 'text/plain', buffer: Buffer.from('this is not a photo') };
    const res = await submitTicket(request, fresh.token, {}, notAnImage);
    expect(res.status()).toBe(400);
    const list = await (await request.get('/api/tickets', { headers: auth(fresh.token) })).json();
    expect(list).toHaveLength(0);
});

test('AT-17 [TC-REP-06] title of 255 characters is accepted (column limit)', async ({ request }) => {
    const res = await submitTicket(request, student.token, { title: 'T'.repeat(255) });
    expect(res.status()).toBe(201);
});

test('AT-18 [TC-REP-07] title of 256 characters is refused with 400, not a server error', async ({ request }) => {
    const res = await submitTicket(request, student.token, { title: 'T'.repeat(256) });
    expect(res.status()).toBe(400);
});

test('AT-19 [TC-REP-08] description of 2001 characters is refused with 400, not a server error', async ({ request }) => {
    const res = await submitTicket(request, student.token, { description: 'D'.repeat(2001) });
    expect(res.status()).toBe(400);
});

test('AT-20 [TC-AI-01] a clear plumbing report is routed to the plumbing staff member', async ({ request }) => {
    const res = await submitTicket(request, student.token, { title: 'Tap leaking in washroom', description: 'The sink tap in the washroom is leaking and the drain is blocked', category: 'PLUMBING' });
    const { id } = await res.json();
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.status).toBe('ASSIGNED');
    expect(detail.assignee.id).toBe(plumber.id);
    expect(detail.aiAnalysis.predictedCategory).toBe('PLUMBING');
    expect(detail.aiAnalysis.confidence).toBeGreaterThanOrEqual(0.7);
    expect(detail.timeline.map((t) => t.status)).toEqual(['REPORTED', 'ASSIGNED']);
});

test('AT-21 [TC-AI-02] an unclear report goes to the admin review queue', async ({ request }) => {
    const res = await submitTicket(request, student.token, REPORTS.unclear);
    const { id } = await res.json();
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.status).toBe('UNDER_REVIEW');
    const queue = await (await request.get('/api/admin/review-queue', { headers: auth(admin) })).json();
    expect(queue.map((t) => t.id)).toContain(id);
});

test('AT-22 [TC-AI-03] a confident report in a category without a department goes to review', async ({ request }) => {
    const res = await submitTicket(request, student.token, REPORTS.security);
    const { id } = await res.json();
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.aiAnalysis.predictedCategory).toBe('SECURITY');
    expect(detail.aiAnalysis.confidence).toBeGreaterThanOrEqual(0.7);
    expect(detail.status).toBe('UNDER_REVIEW');
});

test('AT-23 [TC-TRK-01] student ticket list filters by status', async ({ request }) => {
    const mine = await registerStudent(request, 'Filter Student');
    const assigned = (await (await submitTicket(request, mine.token, REPORTS.plumbing)).json()).id;
    const review = (await (await submitTicket(request, mine.token, REPORTS.unclear)).json()).id;
    await waitForTriage(request, mine.token, assigned);
    await waitForTriage(request, mine.token, review);
    const res = await request.get('/api/tickets?status=UNDER_REVIEW', { headers: auth(mine.token) });
    expect(res.status()).toBe(200);
    const list = await res.json();
    expect(list.map((t) => t.id)).toEqual([review]);
    expect(list.every((t) => t.status === 'UNDER_REVIEW')).toBe(true);
    const all = await (await request.get('/api/tickets', { headers: auth(mine.token) })).json();
    expect(all).toHaveLength(2);
});

test('AT-24 [TC-SEC-03] another student cannot open or comment on the ticket', async ({ request }) => {
    const { id } = await (await submitTicket(request, student.token, {})).json();
    const open = await request.get(`/api/tickets/${id}`, { headers: auth(other.token) });
    expect(open.status()).toBe(403);
    const comment = await request.post(`/api/tickets/${id}/comments`, { headers: auth(other.token), data: { text: 'hello' } });
    expect(comment.status()).toBe(403);
});

test('AT-25 [TC-SEC-04] staff cannot report an issue', async ({ request }) => {
    const res = await submitTicket(request, plumber.token, {});
    expect(res.status()).toBe(403);
});

test('AT-26 [TC-REP-09] an unknown ticket id gives 404', async ({ request }) => {
    const res = await request.get('/api/tickets/99999999', { headers: auth(student.token) });
    expect(res.status()).toBe(404);
});