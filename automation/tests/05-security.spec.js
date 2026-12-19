// SQL injection in login, script and SQL text in tickets.
const { test, expect } = require('@playwright/test');
const { auth, registerStudent, submitTicket } = require('./helpers');

const INJECTIONS = [
    "' OR '1'='1",
    "admin@example.edu' --",
    "x'; DROP TABLE users; --",
];

for (const payload of INJECTIONS) {
    test(`AT-49 [TC-SEC-06] SQL injection in login is refused safely: ${payload}`, async ({ request }) => {
        const res = await request.post('/api/auth/login', { data: { email: payload, password: payload } });
        expect([400, 401]).toContain(res.status());
        const body = await res.json();
        expect(body.token).toBeUndefined();
    });
}

test('AT-50 [TC-SEC-07] script and SQL text in a ticket is stored as plain text', async ({ request }) => {
    const student = await registerStudent(request, 'Injection Student');
    const title = '<script>alert("x")</script>';
    const description = "'; DROP TABLE tickets; --";
    const res = await submitTicket(request, student.token, { title, description });
    expect(res.status()).toBe(201);
    const { id } = await res.json();
    const detail = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
    expect(detail.title).toBe(title);
    expect(detail.description).toBe(description);
    const list = await request.get('/api/tickets', { headers: auth(student.token) });
    expect(list.status()).toBe(200);
});