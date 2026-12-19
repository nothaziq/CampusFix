// Assign, reject, staff creation rules, deactivation, analytics, CSV, admin-only access.
const { test, expect } = require('@playwright/test');
const { ADMIN, PASSWORD, unique, login, adminLogin, auth, registerStudent, createStaff, isolateStaff, submitTicket, waitForTriage, REPORTS } = require('./helpers');

let admin, student, staff;

test.beforeAll(async ({ request }) => {
    admin = await adminLogin(request);
    await isolateStaff(request, admin);
    staff = await createStaff(request, admin, 'Cleaning', 'Cora Cleaner');
    student = await registerStudent(request, 'Admin Flow Student');
});

// A SECURITY report has no department, so it always waits in the review queue.
async function reviewTicket(request) {
    const { id } = await (await submitTicket(request, student.token, REPORTS.security)).json();
    const detail = await waitForTriage(request, student.token, id);
    expect(detail.status).toBe('UNDER_REVIEW');
    return id;
}

test('AT-41 [TC-ADM-01] admin assigns a review ticket to an available staff member', async ({ request }) => {
    const id = await reviewTicket(request);
    const res = await request.post(`/api/admin/tickets/${id}/assign`, { headers: auth(admin), data: { staffId: staff.id } });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body.status).toBe('ASSIGNED');
    expect(body.assignee.id).toBe(staff.id);
    const list = await (await request.get('/api/tickets', { headers: auth(staff.token) })).json();
    expect(list.map((t) => t.id)).toContain(id);
});

test('AT-42 [TC-ADM-02] reject needs a reason; with a reason the ticket is REJECTED', async ({ request }) => {
    const id = await reviewTicket(request);
    const noReason = await request.post(`/api/admin/tickets/${id}/reject`, { headers: auth(admin), data: { reason: ' ' } });
    expect(noReason.status()).toBe(400);
    expect((await noReason.json()).fieldErrors).toHaveProperty('reason');
    const res = await request.post(`/api/admin/tickets/${id}/reject`, { headers: auth(admin), data: { reason: 'Not a campus issue' } });
    expect(res.status()).toBe(200);
    expect((await res.json()).status).toBe('REJECTED');
    const seen = await (await request.get(`/api/tickets/${id}`, { headers: auth(student.token) })).json();
    expect(seen.status).toBe('REJECTED');
    expect(seen.rejectionReason).toBe('Not a campus issue');
});

test('AT-43 [TC-ADM-03] staff creation: 7-character password and unknown department are refused', async ({ request }) => {
    const base = { fullName: 'New Staff', employeeId: 'E-900', specialization: 'IT', department: 'IT' };
    const shortPassword = await request.post('/api/admin/users', { headers: auth(admin), data: { ...base, email: unique('newstaff'), password: 'Short12' } });
    expect(shortPassword.status()).toBe(400);
    const badDepartment = await request.post('/api/admin/users', { headers: auth(admin), data: { ...base, email: unique('newstaff'), password: PASSWORD, department: 'Astronomy' } });
    expect(badDepartment.status()).toBe(400);
    expect((await badDepartment.json()).fieldErrors).toHaveProperty('department');
});

test('AT-44 [TC-ADM-04] assigning to a deactivated staff member is refused; they cannot log in', async ({ request }) => {
    const gone = await createStaff(request, admin, 'Furniture', 'Dan Deactivated');
    const off = await request.patch(`/api/admin/users/${gone.id}/deactivate`, { headers: auth(admin) });
    expect([200, 204]).toContain(off.status());
    const id = await reviewTicket(request);
    const assign = await request.post(`/api/admin/tickets/${id}/assign`, { headers: auth(admin), data: { staffId: gone.id } });
    expect(assign.status()).toBe(400);
    const attempt = await request.post('/api/auth/login', { data: { email: gone.email, password: PASSWORD } });
    expect(attempt.status()).toBe(401);
});

test('AT-45 [TC-ADM-05] analytics lists every status and category and the totals add up', async ({ request }) => {
    const res = await request.get('/api/admin/analytics', { headers: auth(admin) });
    expect(res.status()).toBe(200);
    const report = await res.json();
    expect(Object.keys(report.countsByStatus).sort()).toEqual(['ASSIGNED', 'CLOSED', 'IN_PROGRESS', 'REJECTED', 'REOPENED', 'REPORTED', 'RESOLVED', 'UNDER_REVIEW']);
    expect(Object.keys(report.countsByCategory).sort()).toEqual(['CLEANING', 'ELECTRICAL', 'FURNITURE', 'HVAC', 'NETWORK_IT', 'OTHER', 'PLUMBING', 'SECURITY']);
    const sum = (o) => Object.values(o).reduce((a, b) => a + b, 0);
    expect(sum(report.countsByStatus)).toBe(report.totalTickets);
    expect(sum(report.countsByCategory)).toBe(report.totalTickets);
});

test('AT-46 [TC-ADM-06] analytics export is a CSV file', async ({ request }) => {
    const res = await request.get('/api/admin/analytics/export', { headers: auth(admin) });
    expect(res.status()).toBe(200);
    expect(res.headers()['content-type']).toContain('text/csv');
    expect((await res.text()).startsWith('section,key,value')).toBe(true);
});

test('AT-47 [TC-SEC-05] students and staff cannot call admin endpoints (403)', async ({ request }) => {
    for (const token of [student.token, staff.token]) {
        expect((await request.get('/api/admin/analytics', { headers: auth(token) })).status()).toBe(403);
        expect((await request.get('/api/admin/review-queue', { headers: auth(token) })).status()).toBe(403);
        expect((await request.get('/api/admin/staff', { headers: auth(token) })).status()).toBe(403);
        const create = await request.post('/api/admin/users', { headers: auth(token), data: { fullName: 'X', email: unique('x'), password: PASSWORD, employeeId: 'E-1', department: 'IT' } });
        expect(create.status()).toBe(403);
    }
});

test('AT-48 [TC-ADM-07] admin cannot deactivate their own account', async ({ request }) => {
    const session = await (await request.post('/api/auth/login', { data: { email: ADMIN.email, password: ADMIN.password } })).json();
    const res = await request.patch(`/api/admin/users/${session.userId}/deactivate`, { headers: auth(admin) });
    expect(res.status()).toBe(400);
    const stillWorks = await request.get('/api/admin/analytics', { headers: auth(admin) });
    expect(stillWorks.status()).toBe(200);
});