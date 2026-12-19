# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: 07-token-security.spec.js >> AT-61 [TC-SEC-08] an ADMIN token signed with the public fallback secret is refused
- Location: tests\07-token-security.spec.js:16:1

# Error details

```
Error: expect(received).toBe(expected) // Object.is equality

Expected: 401
Received: 200
```

# Test source

```ts
  1  | // Token security (NFR2): tokens signed with the public fallback secret, tokens for users that do
  2  | // not exist, and tokens of deactivated accounts must all be refused.
  3  | const crypto = require('crypto');
  4  | const { test, expect } = require('@playwright/test');
  5  | const { ADMIN, login, auth, createStaff, PASSWORD, unique, registerStudent } = require('./helpers');
  6  | 
  7  | const FALLBACK_SECRET = 'dev-only-secret-change-me-dev-only-secret-0123456789'; // application.properties
  8  | 
  9  | function forge(sub, role) {
  10 |     const b64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
  11 |     const now = Math.floor(Date.now() / 1000);
  12 |     const hp = `${b64({ alg: 'HS256', typ: 'JWT' })}.${b64({ sub: String(sub), role, iat: now, exp: now + 3600 })}`;
  13 |     return `${hp}.${crypto.createHmac('sha256', FALLBACK_SECRET).update(hp).digest('base64url')}`;
  14 | }
  15 | 
  16 | test('AT-61 [TC-SEC-08] an ADMIN token signed with the public fallback secret is refused', async ({ request }) => {
  17 |     const res = await request.get('/api/admin/analytics', { headers: auth(forge(1, 'ADMIN')) });
> 18 |     expect(res.status()).toBe(401);
     |                          ^ Error: expect(received).toBe(expected) // Object.is equality
  19 | });
  20 | 
  21 | test('AT-62 [TC-SEC-09] a token for a user id that does not exist is refused', async ({ request }) => {
  22 |     const res = await request.get('/api/admin/staff', { headers: auth(forge(99999999, 'ADMIN')) });
  23 |     expect(res.status()).toBe(401);
  24 | });
  25 | 
  26 | test('AT-63 [TC-SEC-10] a deactivated account\'s existing token stops working', async ({ request }) => {
  27 |     const admin = await login(request, ADMIN.email, ADMIN.password);
  28 |     const staff = await createStaff(request, admin, 'IT', 'Soon Deactivated');
  29 |     const before = await request.get('/api/tickets', { headers: auth(staff.token) });
  30 |     expect(before.status()).toBe(200);
  31 |     const off = await request.patch(`/api/admin/users/${staff.id}/deactivate`, { headers: auth(admin) });
  32 |     expect([200, 204]).toContain(off.status());
  33 |     const after = await request.get('/api/tickets', { headers: auth(staff.token) });
  34 |     expect(after.status()).toBe(401);
  35 | });
  36 | 
  37 | test('AT-64 [TC-SEC-11] login does not reveal whether an email is registered', async ({ request }) => {
  38 |     const student = await registerStudent(request, 'Enumeration Student');
  39 |     const known = await request.post('/api/auth/login', { data: { email: student.email, password: 'WrongPass1' } });
  40 |     const unknown = await request.post('/api/auth/login', { data: { email: unique('nobody'), password: 'WrongPass1' } });
  41 |     expect(known.status()).toBe(401);
  42 |     expect(unknown.status()).toBe(401);
  43 |     const a = await known.json();
  44 |     const b = await unknown.json();
  45 |     expect(a.error).toBe(b.error);
  46 |     expect(a.message).toBe(b.message);
  47 | });
  48 | 
  49 | test('AT-65 [TC-SEC-12] responses carry the basic security headers', async ({ request }) => {
  50 |     const res = await request.get('/api/health');
  51 |     const headers = res.headers();
  52 |     expect(headers['x-content-type-options']).toBe('nosniff');
  53 |     expect(headers['x-frame-options']).toBeTruthy();
  54 |     expect(headers['cache-control']).toBeTruthy();
  55 | });
```