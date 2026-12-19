// Token security (NFR2): tokens signed with the public fallback secret, tokens for users that do
// not exist, and tokens of deactivated accounts must all be refused.
const crypto = require('crypto');
const { test, expect } = require('@playwright/test');
const { ADMIN, login, auth, createStaff, PASSWORD, unique, registerStudent } = require('./helpers');

const FALLBACK_SECRET = 'dev-only-secret-change-me-dev-only-secret-0123456789'; // application.properties

function forge(sub, role) {
    const b64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
    const now = Math.floor(Date.now() / 1000);
    const hp = `${b64({ alg: 'HS256', typ: 'JWT' })}.${b64({ sub: String(sub), role, iat: now, exp: now + 3600 })}`;
    return `${hp}.${crypto.createHmac('sha256', FALLBACK_SECRET).update(hp).digest('base64url')}`;
}

test('AT-61 [TC-SEC-08] an ADMIN token signed with the public fallback secret is refused', async ({ request }) => {
    const res = await request.get('/api/admin/analytics', { headers: auth(forge(1, 'ADMIN')) });
    expect(res.status()).toBe(401);
});

test('AT-62 [TC-SEC-09] a token for a user id that does not exist is refused', async ({ request }) => {
    const res = await request.get('/api/admin/staff', { headers: auth(forge(99999999, 'ADMIN')) });
    expect(res.status()).toBe(401);
});

test('AT-63 [TC-SEC-10] a deactivated account\'s existing token stops working', async ({ request }) => {
    const admin = await login(request, ADMIN.email, ADMIN.password);
    const staff = await createStaff(request, admin, 'IT', 'Soon Deactivated');
    const before = await request.get('/api/tickets', { headers: auth(staff.token) });
    expect(before.status()).toBe(200);
    const off = await request.patch(`/api/admin/users/${staff.id}/deactivate`, { headers: auth(admin) });
    expect([200, 204]).toContain(off.status());
    const after = await request.get('/api/tickets', { headers: auth(staff.token) });
    expect(after.status()).toBe(401);
});

test('AT-64 [TC-SEC-11] login does not reveal whether an email is registered', async ({ request }) => {
    const student = await registerStudent(request, 'Enumeration Student');
    const known = await request.post('/api/auth/login', { data: { email: student.email, password: 'WrongPass1' } });
    const unknown = await request.post('/api/auth/login', { data: { email: unique('nobody'), password: 'WrongPass1' } });
    expect(known.status()).toBe(401);
    expect(unknown.status()).toBe(401);
    const a = await known.json();
    const b = await unknown.json();
    expect(a.error).toBe(b.error);
    expect(a.message).toBe(b.message);
});

test('AT-65 [TC-SEC-12] responses carry the basic security headers', async ({ request }) => {
    const res = await request.get('/api/health');
    const headers = res.headers();
    expect(headers['x-content-type-options']).toBe('nosniff');
    expect(headers['x-frame-options']).toBeTruthy();
    expect(headers['cache-control']).toBeTruthy();
});