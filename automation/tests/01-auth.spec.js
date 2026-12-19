// Registration rules, login, JWT, lockout boundary, missing and tampered tokens.
const { test, expect } = require('@playwright/test');
const { unique, PASSWORD, login, auth } = require('./helpers');

let studentCounter = 0;
const studentId = () => '25' + (Date.now() % 1_000_000) + (++studentCounter);

function registerBody(email, password = PASSWORD) {
    return { fullName: 'Auth Tester', email, password, studentId: studentId(), program: 'BSSE', semester: 3 };
}

async function register(request, { email, password }) {
    const res = await request.post('/api/auth/register', { data: registerBody(email, password) });
    expect(res.status()).toBe(201);
    return res;
}

test('AT-01 [-] health endpoint reports UP', async ({ request }) => {
    const res = await request.get('/api/health');
    expect(res.status()).toBe(200);
    expect((await res.json()).status).toBe('UP');
});

test('AT-02 [TC-AUTH-01] register a student with valid data', async ({ request }) => {
    const email = unique('reg');
    const res = await register(request, { email });
    const body = await res.json();
    expect(body.email).toBe(email);
    expect(body.role).toBe('STUDENT');
    expect(body.userId).toBeGreaterThan(0);
});

test('AT-03 [TC-AUTH-02] register refuses a non-university email', async ({ request }) => {
    const res = await request.post('/api/auth/register', { data: registerBody(`someone.${Date.now()}@gmail.com`) });
    expect(res.status()).toBe(400);
    expect((await res.json()).error).toBe('VALIDATION_FAILED');
});

test('AT-04 [TC-AUTH-03] password boundary: 7 characters refused, 8 accepted', async ({ request }) => {
    const short = await request.post('/api/auth/register', { data: registerBody(unique('pw7'), 'Abcde12') });
    expect(short.status()).toBe(400);
    const ok = await request.post('/api/auth/register', { data: registerBody(unique('pw8'), 'Abcdef12') });
    expect(ok.status()).toBe(201);
});

test('AT-05 [TC-AUTH-04] register refuses an email that is already used', async ({ request }) => {
    const email = unique('dup');
    await register(request, { email });
    const again = await request.post('/api/auth/register', { data: registerBody(email) });
    expect(again.status()).toBe(400);
    expect((await again.json()).error).toBe('VALIDATION_FAILED');
});

test('AT-06 [TC-AUTH-05] login returns a 24-hour JWT and the role', async ({ request }) => {
    const email = unique('login');
    await register(request, { email });
    const res = await request.post('/api/auth/login', { data: { email, password: PASSWORD } });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body.token.split('.')).toHaveLength(3);
    expect(body.expiresInSeconds).toBe(24 * 60 * 60);
    expect(body.role).toBe('STUDENT');
});

test('AT-07 [TC-AUTH-06] wrong password gives 401 BAD_CREDENTIALS', async ({ request }) => {
    const email = unique('wrong');
    await register(request, { email });
    const res = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
    expect(res.status()).toBe(401);
    expect((await res.json()).error).toBe('BAD_CREDENTIALS');
});

test('AT-08 [TC-AUTH-07] five failed logins lock the account, even for the right password', async ({ request }) => {
    const email = unique('lock');
    await register(request, { email, password: PASSWORD });
    for (let i = 1; i <= 5; i++) {
        const res = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
        expect(res.status()).toBe(401);
    }
    const right = await request.post('/api/auth/login', { data: { email, password: PASSWORD } });
    expect(right.status()).toBe(401);
    const body = await right.json();
    expect(body.error).toBe('ACCOUNT_LOCKED');
    expect(body.message).toContain('Try again in');
});

test('AT-08b [TC-AUTH-09] the fifth failure itself tells the user the account is now locked', async ({ request }) => {
    const email = unique('lock5');
    await register(request, { email, password: PASSWORD });
    let last;
    for (let i = 1; i <= 5; i++) last = await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
    expect((await last.json()).error).toBe('ACCOUNT_LOCKED');
});

test('AT-09 [TC-AUTH-08] four failures do not lock the account (boundary)', async ({ request }) => {
    const email = unique('four');
    await register(request, { email, password: PASSWORD });
    for (let i = 0; i < 4; i++) await request.post('/api/auth/login', { data: { email, password: 'WrongPass1' } });
    const token = await login(request, email, PASSWORD);
    expect(token).toBeTruthy();
});

test('AT-10 [TC-SEC-01] protected endpoints refuse requests without a token', async ({ request }) => {
    const calls = [
        ['get', '/api/tickets'],
        ['get', '/api/tickets/1'],
        ['get', '/api/notifications'],
        ['get', '/api/admin/staff'],
        ['get', '/api/admin/analytics'],
        ['post', '/api/tickets/1/start'],
    ];
    for (const [method, path] of calls) {
        const res = await request[method](path);
        expect(res.status(), `${method.toUpperCase()} ${path}`).toBe(401);
    }
});

test('AT-11 [TC-SEC-02] a tampered token is refused', async ({ request }) => {
    const email = unique('tamper');
    await register(request, { email });
    const token = await login(request, email, PASSWORD);
    const tampered = token.slice(0, -3) + (token.endsWith('abc') ? 'xyz' : 'abc');
    const res = await request.get('/api/tickets', { headers: auth(tampered) });
    expect(res.status()).toBe(401);
});