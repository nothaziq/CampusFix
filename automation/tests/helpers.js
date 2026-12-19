// Shared helpers: unique test data, login, and polling for the background AI analysis.
const { expect } = require('@playwright/test');

const RUN = Date.now().toString(36);
let counter = 0;
const unique = (prefix) => `${prefix}.${RUN}.${++counter}@example.edu`;
const PASSWORD = 'TestPass123';
const ADMIN = { email: process.env.ADMIN_EMAIL || 'admin@example.edu', password: process.env.ADMIN_PASSWORD || '' };

// A valid 1x1 PNG, used as the report photo.
const PNG = {
    name: 'photo.png',
    mimeType: 'image/png',
    buffer: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==', 'base64'),
};

async function login(request, email, password) {
    const res = await request.post('/api/auth/login', { data: { email, password } });
    expect(res.status(), `login ${email}`).toBe(200);
    return (await res.json()).token;
}

const auth = (token) => ({ Authorization: `Bearer ${token}` });

async function adminLogin(request) {
    return login(request, ADMIN.email, ADMIN.password);
}

async function registerStudent(request, name = 'Test Student') {
    const email = unique('student');
    const res = await request.post('/api/auth/register', {
        data: { fullName: name, email, password: PASSWORD, studentId: '24' + (counter + 1000), program: 'BSSE', semester: 5 },
    });
    expect(res.status()).toBe(201);
    const token = await login(request, email, PASSWORD);
    return { email, token, userId: (await res.json()).userId };
}

async function createStaff(request, adminToken, department, name = 'Test Staff') {
    const email = unique('staff');
    const res = await request.post('/api/admin/users', {
        headers: auth(adminToken),
        data: { fullName: name, email, password: PASSWORD, employeeId: 'E-' + counter, specialization: department, department },
    });
    expect(res.status()).toBe(201);
    const body = await res.json();
    return { email, id: body.id, token: await login(request, email, PASSWORD) };
}

// Routing picks the least-loaded available staff member, so tests that check routing first
// deactivate every existing staff member and then create their own.
// WARNING: run the suite against a throw-away backend, deactivated users cannot be reactivated.
async function isolateStaff(request, adminToken) {
    const res = await request.get('/api/admin/staff', { headers: auth(adminToken) });
    expect(res.status()).toBe(200);
    for (const s of (await res.json()).filter((x) => x.active)) {
        await request.patch(`/api/admin/users/${s.id}/deactivate`, { headers: auth(adminToken) });
    }
}

async function submitTicket(request, token, fields, image) {
    const multipart = { title: 'Title', description: 'Description', building: 'Block A', floor: '2', room: '204', category: 'OTHER', ...fields };
    for (const k of Object.keys(multipart)) if (multipart[k] === undefined) delete multipart[k];
    if (image) multipart.image = image;
    return request.post('/api/tickets', { headers: auth(token), multipart });
}

// The AI runs in the background after the ticket is saved, so wait until it leaves REPORTED.
async function waitForTriage(request, token, id) {
    let detail;
    await expect.poll(async () => {
        const res = await request.get(`/api/tickets/${id}`, { headers: auth(token) });
        detail = await res.json();
        return detail.status;
    }, { timeout: 15_000, intervals: [200, 300, 500] }).not.toBe('REPORTED');
    return detail;
}

// Report texts that the rule-based mock AI classifies the same way every time.
const REPORTS = {
    plumbing: { title: 'Tap leaking in washroom', description: 'The sink tap in the washroom is leaking and the drain is blocked', category: 'PLUMBING' },
    electrical: { title: 'Lights not working', description: 'The ceiling lights and the power socket switch are dead', category: 'ELECTRICAL' },
    unclear: { title: 'Something is wrong', description: 'Please have a look when you can', category: 'OTHER' },
    security: { title: 'Stranger at the gate', description: 'An unknown stranger keeps trying the door lock of the lab at night', category: 'SECURITY' },
};

module.exports = {
    unique, PASSWORD, ADMIN, PNG, REPORTS,
    login, adminLogin, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage,
};