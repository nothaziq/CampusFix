# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: 06-input-limits.spec.js >> AT-60 [TC-VAL-09] rejection reason of 1001 characters gives 400, not 500
- Location: tests\06-input-limits.spec.js:73:1

# Error details

```
Error: expect(received).toBe(expected) // Object.is equality

Expected: 400
Received: 500
```

# Test source

```ts
  1  | // Database column limits, malformed JSON, unknown enum values, data integrity after a failure.
  2  | // A value above a column limit must give 400, never a 500 from the database.
  3  | const { test, expect } = require('@playwright/test');
  4  | const { ADMIN, login, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, REPORTS } = require('./helpers');
  5  | 
  6  | let admin, student, electrician, id;
  7  | const post = (request, token, action, data) => request.post(`/api/tickets/${id}/${action}`, { headers: auth(token), data });
  8  | 
  9  | test.beforeAll(async ({ request }) => {
  10 |     admin = await login(request, ADMIN.email, ADMIN.password);
  11 |     await isolateStaff(request, admin);
  12 |     electrician = await createStaff(request, admin, 'Electrical', 'Limit Electrician');
  13 |     student = await registerStudent(request, 'Limits Student');
  14 |     const res = await submitTicket(request, student.token, REPORTS.electrical);
  15 |     id = (await res.json()).id;
  16 |     const detail = await waitForTriage(request, student.token, id);
  17 |     expect(detail.status).toBe('ASSIGNED');
  18 |     const start = await post(request, electrician.token, 'start');
  19 |     expect(start.status()).toBe(200);
  20 | });
  21 | 
  22 | test('AT-51 [TC-VAL-01] comment of 1000 characters is accepted (boundary)', async ({ request }) => {
  23 |     const res = await post(request, student.token, 'comments', { text: 'C'.repeat(1000) });
  24 |     expect([200, 201]).toContain(res.status());
  25 | });
  26 | 
  27 | test('AT-52 [TC-VAL-02] comment of 1001 characters gives 400, not 500', async ({ request }) => {
  28 |     const res = await post(request, student.token, 'comments', { text: 'C'.repeat(1001) });
  29 |     expect(res.status()).toBe(400);
  30 | });
  31 | 
  32 | test('AT-53 [TC-VAL-03] building name of 256 characters gives 400, not 500', async ({ request }) => {
  33 |     const res = await submitTicket(request, student.token, { building: 'B'.repeat(256) });
  34 |     expect(res.status()).toBe(400);
  35 | });
  36 | 
  37 | test('AT-54 [TC-VAL-04] resolution note of 1001 characters gives 400, not 500', async ({ request }) => {
  38 |     const res = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'N'.repeat(1001) } });
  39 |     expect(res.status()).toBe(400);
  40 | });
  41 | 
  42 | test('AT-55 [TC-VAL-05] an unknown status filter gives 400, not 500', async ({ request }) => {
  43 |     const res = await request.get('/api/tickets?status=NOT_A_STATUS', { headers: auth(student.token) });
  44 |     expect(res.status()).toBe(400);
  45 | });
  46 | 
  47 | test('AT-56 [TC-VAL-06] malformed JSON in login gives 400, not 500', async ({ request }) => {
  48 |     const res = await request.post('/api/auth/login', { headers: { 'Content-Type': 'application/json' }, data: '{ this is not json' });
  49 |     expect(res.status()).toBe(400);
  50 | });
  51 | 
  52 | test('AT-57 [TC-VAL-07] a non-numeric rating gives 400, not 500', async ({ request }) => {
  53 |     const res = await post(request, student.token, 'confirm', { rating: 'five' });
  54 |     expect(res.status()).toBe(400);
  55 | });
  56 | 
  57 | test('AT-58 [TC-VAL-08] an unknown category value gives 400, not 500', async ({ request }) => {
  58 |     const res = await submitTicket(request, student.token, { category: 'NOT_A_CATEGORY' });
  59 |     expect(res.status()).toBe(400);
  60 | });
  61 | 
  62 | test('AT-59 [TC-REL-01] a request that fails on the server leaves the ticket unchanged', async ({ request }) => {
  63 |     // Send a resolve request that fails (note above the column limit), whatever status it gets.
  64 |     const failing = await request.post(`/api/tickets/${id}/resolve`, { headers: auth(electrician.token), multipart: { note: 'N'.repeat(1001) } });
  65 |     expect([400, 500]).toContain(failing.status());
  66 |     const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
  67 |     expect(detail.status).toBe('IN_PROGRESS');
  68 |     expect(detail.resolvedAt).toBeNull();
  69 |     expect(detail.resolutionNote).toBeNull();
  70 |     expect(detail.timeline.map((t) => t.status)).toEqual(['REPORTED', 'ASSIGNED', 'IN_PROGRESS']);
  71 | });
  72 | 
  73 | test('AT-60 [TC-VAL-09] rejection reason of 1001 characters gives 400, not 500', async ({ request }) => {
  74 |     const review = (await (await submitTicket(request, student.token, REPORTS.security)).json()).id;
  75 |     const detail = await waitForTriage(request, student.token, review);
  76 |     expect(detail.status).toBe('UNDER_REVIEW');
  77 |     const res = await request.post(`/api/admin/tickets/${review}/reject`, { headers: auth(admin), data: { reason: 'R'.repeat(1001) } });
> 78 |     expect(res.status()).toBe(400);
     |                          ^ Error: expect(received).toBe(expected) // Object.is equality
  79 | });
```