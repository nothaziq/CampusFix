# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: 02-tickets.spec.js >> AT-19 [TC-REP-08] description of 2001 characters is refused with 400, not a server error
- Location: tests\02-tickets.spec.js:70:1

# Error details

```
Error: expect(received).toBe(expected) // Object.is equality

Expected: 400
Received: 500
```

# Test source

```ts
  1   | // Report validation, photos, length boundaries, AI routing and review queue, access rules.
  2   | const { test, expect } = require('@playwright/test');
  3   | const { adminLogin, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, PNG, REPORTS } = require('./helpers');
  4   | 
  5   | let admin, student, other, plumber;
  6   | 
  7   | test.beforeAll(async ({ request }) => {
  8   |     admin = await adminLogin(request);
  9   |     await isolateStaff(request, admin);
  10  |     plumber = await createStaff(request, admin, 'Plumbing', 'Pat Plumber');
  11  |     student = await registerStudent(request, 'Report Student');
  12  |     other = await registerStudent(request, 'Other Student');
  13  | });
  14  | 
  15  | test('AT-12 [TC-REP-01] a valid report is saved as REPORTED with a display id', async ({ request }) => {
  16  |     const res = await submitTicket(request, student.token, {});
  17  |     expect(res.status()).toBe(201);
  18  |     const body = await res.json();
  19  |     expect(body.status).toBe('REPORTED');
  20  |     expect(body.displayId).toMatch(/^CF-\d+$/);
  21  | });
  22  | 
  23  | for (const field of ['title', 'description', 'building']) {
  24  |     test(`AT-13 [TC-REP-02] a blank ${field} is refused with a field error`, async ({ request }) => {
  25  |         const res = await submitTicket(request, student.token, { [field]: '' });
  26  |         expect(res.status()).toBe(400);
  27  |         const body = await res.json();
  28  |         expect(body.error).toBe('VALIDATION_FAILED');
  29  |         expect(body.fieldErrors).toHaveProperty(field);
  30  |     });
  31  | }
  32  | 
  33  | test('AT-14 [TC-REP-03] a missing category is refused', async ({ request }) => {
  34  |     const res = await submitTicket(request, student.token, { category: undefined });
  35  |     expect(res.status()).toBe(400);
  36  |     expect((await res.json()).fieldErrors).toHaveProperty('category');
  37  | });
  38  | 
  39  | test('AT-15 [TC-REP-04] a PNG photo is stored and can be downloaded by the reporter', async ({ request }) => {
  40  |     const res = await submitTicket(request, student.token, {}, PNG);
  41  |     expect(res.status()).toBe(201);
  42  |     const { id } = await res.json();
  43  |     const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
  44  |     expect(detail.attachments).toHaveLength(1);
  45  |     expect(detail.attachments[0].kind).toBe('REPORT');
  46  |     const photo = await request.get(`/api/attachments/${detail.attachments[0].id}`, { headers: auth(student.token) });
  47  |     expect(photo.status()).toBe(200);
  48  |     expect(photo.headers()['content-type']).toContain('image/png');
  49  | });
  50  | 
  51  | test('AT-16 [TC-REP-05] a non-image file is refused and no ticket is created', async ({ request }) => {
  52  |     const fresh = await registerStudent(request, 'Photo Student');
  53  |     const notAnImage = { name: 'notes.txt', mimeType: 'text/plain', buffer: Buffer.from('this is not a photo') };
  54  |     const res = await submitTicket(request, fresh.token, {}, notAnImage);
  55  |     expect(res.status()).toBe(400);
  56  |     const list = await (await request.get('/api/tickets', { headers: auth(fresh.token) })).json();
  57  |     expect(list).toHaveLength(0);
  58  | });
  59  | 
  60  | test('AT-17 [TC-REP-06] title of 255 characters is accepted (column limit)', async ({ request }) => {
  61  |     const res = await submitTicket(request, student.token, { title: 'T'.repeat(255) });
  62  |     expect(res.status()).toBe(201);
  63  | });
  64  | 
  65  | test('AT-18 [TC-REP-07] title of 256 characters is refused with 400, not a server error', async ({ request }) => {
  66  |     const res = await submitTicket(request, student.token, { title: 'T'.repeat(256) });
  67  |     expect(res.status()).toBe(400);
  68  | });
  69  | 
  70  | test('AT-19 [TC-REP-08] description of 2001 characters is refused with 400, not a server error', async ({ request }) => {
  71  |     const res = await submitTicket(request, student.token, { description: 'D'.repeat(2001) });
> 72  |     expect(res.status()).toBe(400);
      |                          ^ Error: expect(received).toBe(expected) // Object.is equality
  73  | });
  74  | 
  75  | test('AT-20 [TC-AI-01] a clear plumbing report is routed to the plumbing staff member', async ({ request }) => {
  76  |     const res = await submitTicket(request, student.token, { title: 'Tap leaking in washroom', description: 'The sink tap in the washroom is leaking and the drain is blocked', category: 'PLUMBING' });
  77  |     const { id } = await res.json();
  78  |     const detail = await waitForTriage(request, student.token, id);
  79  |     expect(detail.status).toBe('ASSIGNED');
  80  |     expect(detail.assignee.id).toBe(plumber.id);
  81  |     expect(detail.aiAnalysis.predictedCategory).toBe('PLUMBING');
  82  |     expect(detail.aiAnalysis.confidence).toBeGreaterThanOrEqual(0.7);
  83  |     expect(detail.timeline.map((t) => t.status)).toEqual(['REPORTED', 'ASSIGNED']);
  84  | });
  85  | 
  86  | test('AT-21 [TC-AI-02] an unclear report goes to the admin review queue', async ({ request }) => {
  87  |     const res = await submitTicket(request, student.token, REPORTS.unclear);
  88  |     const { id } = await res.json();
  89  |     const detail = await waitForTriage(request, student.token, id);
  90  |     expect(detail.status).toBe('UNDER_REVIEW');
  91  |     const queue = await (await request.get('/api/admin/review-queue', { headers: auth(admin) })).json();
  92  |     expect(queue.map((t) => t.id)).toContain(id);
  93  | });
  94  | 
  95  | test('AT-22 [TC-AI-03] a confident report in a category without a department goes to review', async ({ request }) => {
  96  |     const res = await submitTicket(request, student.token, REPORTS.security);
  97  |     const { id } = await res.json();
  98  |     const detail = await waitForTriage(request, student.token, id);
  99  |     expect(detail.aiAnalysis.predictedCategory).toBe('SECURITY');
  100 |     expect(detail.aiAnalysis.confidence).toBeGreaterThanOrEqual(0.7);
  101 |     expect(detail.status).toBe('UNDER_REVIEW');
  102 | });
  103 | 
  104 | test('AT-23 [TC-TRK-01] student ticket list filters by status', async ({ request }) => {
  105 |     const mine = await registerStudent(request, 'Filter Student');
  106 |     const assigned = (await (await submitTicket(request, mine.token, REPORTS.plumbing)).json()).id;
  107 |     const review = (await (await submitTicket(request, mine.token, REPORTS.unclear)).json()).id;
  108 |     await waitForTriage(request, mine.token, assigned);
  109 |     await waitForTriage(request, mine.token, review);
  110 |     const res = await request.get('/api/tickets?status=UNDER_REVIEW', { headers: auth(mine.token) });
  111 |     expect(res.status()).toBe(200);
  112 |     const list = await res.json();
  113 |     expect(list.map((t) => t.id)).toEqual([review]);
  114 |     expect(list.every((t) => t.status === 'UNDER_REVIEW')).toBe(true);
  115 |     const all = await (await request.get('/api/tickets', { headers: auth(mine.token) })).json();
  116 |     expect(all).toHaveLength(2);
  117 | });
  118 | 
  119 | test('AT-24 [TC-SEC-03] another student cannot open or comment on the ticket', async ({ request }) => {
  120 |     const { id } = await (await submitTicket(request, student.token, {})).json();
  121 |     const open = await request.get(`/api/tickets/${id}`, { headers: auth(other.token) });
  122 |     expect(open.status()).toBe(403);
  123 |     const comment = await request.post(`/api/tickets/${id}/comments`, { headers: auth(other.token), data: { text: 'hello' } });
  124 |     expect(comment.status()).toBe(403);
  125 | });
  126 | 
  127 | test('AT-25 [TC-SEC-04] staff cannot report an issue', async ({ request }) => {
  128 |     const res = await submitTicket(request, plumber.token, {});
  129 |     expect(res.status()).toBe(403);
  130 | });
  131 | 
  132 | test('AT-26 [TC-REP-09] an unknown ticket id gives 404', async ({ request }) => {
  133 |     const res = await request.get('/api/tickets/99999999', { headers: auth(student.token) });
  134 |     expect(res.status()).toBe(404);
  135 | });
```