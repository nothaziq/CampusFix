# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: 01-auth.spec.js >> AT-08b [TC-AUTH-09] the fifth failure itself tells the user the account is now locked
- Location: tests\01-auth.spec.js:87:1

# Error details

```
Error: expect(received).toBe(expected) // Object.is equality

Expected: "ACCOUNT_LOCKED"
Received: "BAD_CREDENTIALS"
```

# Test source

```ts
  1   | // Registration rules, login, JWT, lockout boundary, missing and tampered tokens.
  2   | const { test, expect } = require('@playwright/test');
  3   | const { unique, PASSWORD, login, auth } = require('./helpers');
  4   | 
  5   | let studentCounter = 0;
  6   | const studentId = () => '25' + (Date.now() % 1_000_000) + (++studentCounter);
  7   | 
  8   | function registerBody(email, password = PASSWORD) {
  9   |     return { fullName: 'Auth Tester', email, password, studentId: studentId(), program: 'BSSE', semester: 3 };
  10  | }
  11  | 
  12  | async function register(request, { email, password }) {
  13  |     const res = await request.post('/api/auth/register', { data: registerBody(email, password) });
  14  |     expect(res.status()).toBe(201);
  15  |     return res;
  16  | }
  17  | 
  18  | test('AT-01 [-] health endpoint reports UP', async ({ request }) => {
  19  |     const res = await request.get('/api/health');
  20  |     expect(res.status()).toBe(200);
  21  |     expect((await res.json()).status).toBe('UP');
  22  | });
  23  | 
  24  | test('AT-02 [TC-AUTH-01] register a student with valid data', async ({ request }) => {
  25  |     const email = unique('reg');
  26  |     const res = await register(request, { email });
  27  |     const body = await res.json();
  28  |     expect(body.email).toBe(email);
  29  |     expect(body.role).toBe('STUDENT');
  30  |     expect(body.userId).toBeGreaterThan(0);
  31  | });
  32  | 
  33  | test('AT-03 [TC-AUTH-02] register refuses a non-university email', async ({ request }) => {
  34  |     const res = await request.post('/api/auth/register', { data: registerBody(`someone.${Date.now()}@gmail.com`) });
  35  |     expect(res.status()).toBe(400);
  36  |     expect((await res.json()).error).toBe('VALIDATION_FAILED');
  37  | });
  38  | 
  39  | test('AT-04 [TC-AUTH-03] password boundary: 7 characters refused, 8 accepted', async ({ request }) => {
  40  |     const short = await request.post('/api/auth/register', { data: registerBody(unique('pw7'), 'Abcde12') });
  41  |     expect(short.status()).toBe(400);
  42  |     const ok = await request.post('/api/auth/register', { data: registerBody(unique('pw8'), 'Abcdef12') });
  43  |     expect(ok.status()).toBe(201);
  44  | });
  45  | 
  46  | test('AT-05 [TC-AUTH-04] register refuses an email that is already used', async ({ request }) => {
  47  |     const email = unique('dup');
  48  |     await register(request, { email });
  49  |     const again = await request.post('/api/auth/register', { data: registerBody(email) });
  50  |     expect(again.status()).toBe(400);
  51  |     expect((await again.json()).error).toBe('VALIDATION_FAILED');
  52  | });
  53  | 
  54  | test('AT-06 [TC-AUTH-05] login returns a 24-hour JWT and the role', async ({ request }) => {
  55  |     const email = unique('login');
  56  |     await register(request, { email });
  57  |     const res = await request.post('/api/auth/login', { data: { email, password: PASSWORD } });
  58  |     expect(res.status()).toBe(200);
  59  |     const body = await res.json();
  60  |     expect(body.token.split('.')).toHaveLength(3);
  61  |     expect(body.expiresInSeconds).toBe(24 * 60 * 60);
  62  |     expect(body.role).toBe('STUDENT');
  63  | });
  64  | 
  65  | test('AT-07 [TC-AUTH-06] wrong password gives 401 BAD_CREDENTIALS', async ({ request }) => {
  66  |     const email = unique('wrong');
  67  |     await register(request, { email });
  68  |     const res = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
  69  |     expect(res.status()).toBe(401);
  70  |     expect((await res.json()).error).toBe('BAD_CREDENTIALS');
  71  | });
  72  | 
  73  | test('AT-08 [TC-AUTH-07] five failed logins lock the account, even for the right password', async ({ request }) => {
  74  |     const email = unique('lock');
  75  |     await register(request, { email, password: PASSWORD });
  76  |     for (let i = 1; i <= 5; i++) {
  77  |         const res = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
  78  |         expect(res.status()).toBe(401);
  79  |     }
  80  |     const right = await request.post('/api/auth/login', { data: { email, password: PASSWORD } });
  81  |     expect(right.status()).toBe(401);
  82  |     const body = await right.json();
  83  |     expect(body.error).toBe('ACCOUNT_LOCKED');
  84  |     expect(body.message).toContain('Try again in');
  85  | });
  86  | 
  87  | test('AT-08b [TC-AUTH-09] the fifth failure itself tells the user the account is now locked', async ({ request }) => {
  88  |     const email = unique('lock5');
  89  |     await register(request, { email, password: PASSWORD });
  90  |     let last;
  91  |     for (let i = 1; i <= 5; i++) last = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
> 92  |     expect((await last.json()).error).toBe('ACCOUNT_LOCKED');
      |                                       ^ Error: expect(received).toBe(expected) // Object.is equality
  93  | });
  94  | 
  95  | test('AT-09 [TC-AUTH-08] four failures do not lock the account (boundary)', async ({ request }) => {
  96  |     const email = unique('four');
  97  |     await register(request, { email, password: PASSWORD });
  98  |     for (let i = 0; i < 4; i++) await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
  99  |     const token = await login(request, email, PASSWORD);
  100 |     expect(token).toBeTruthy();
  101 | });
  102 | 
  103 | test('AT-10 [TC-SEC-01] protected endpoints refuse requests without a token', async ({ request }) => {
  104 |     const calls = [
  105 |         ['get', '/api/tickets'],
  106 |         ['get', '/api/tickets/1'],
  107 |         ['get', '/api/notifications'],
  108 |         ['get', '/api/admin/staff'],
  109 |         ['get', '/api/admin/analytics'],
  110 |         ['post', '/api/tickets/1/start'],
  111 |     ];
  112 |     for (const [method, path] of calls) {
  113 |         const res = await request[method](path);
  114 |         expect(res.status(), `${method.toUpperCase()} ${path}`).toBe(401);
  115 |     }
  116 | });
  117 | 
  118 | test('AT-11 [TC-SEC-02] a tampered token is refused', async ({ request }) => {
  119 |     const email = unique('tamper');
  120 |     await register(request, { email });
  121 |     const token = await login(request, email, PASSWORD);
  122 |     const tampered = token.slice(0, -3) + (token.endsWith('abc') ? 'xyz' : 'abc');
  123 |     const res = await request.get('/api/tickets', { headers: auth(tampered) });
  124 |     expect(res.status()).toBe(401);
  125 | });
```