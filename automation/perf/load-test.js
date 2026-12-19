// Load test for the CampusFix backend (NFR-PERF-01: p95 of normal API calls within 2 seconds).
// Node.js 22 script, fetch and concurrent virtual users. Each virtual user sends its requests
// one after another; the users of one level run at the same time.
//
// Usage (backend running with the mock AI and ADMIN_PASSWORD set):
//   $env:ADMIN_PASSWORD = "<admin password>"
//   node perf/load-test.js > results/perf.json
// The JSON goes to stdout, progress goes to stderr.
//
// Optional settings: CAMPUSFIX_URL, ADMIN_EMAIL, LEVELS=1,10,25,50, REQUESTS_PER_USER=20,
// STUDENTS=50, SEED_TICKETS=500.

const BASE = process.env.CAMPUSFIX_URL || 'http://localhost:8080';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL || 'admin@example.edu';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || '';
const LEVELS = (process.env.LEVELS || '1,10,25,50').split(',').map(Number);
const REQUESTS_PER_USER = Number(process.env.REQUESTS_PER_USER || 20);
const STUDENTS = Number(process.env.STUDENTS || 50);
const SEED_TICKETS = Number(process.env.SEED_TICKETS || 500);
const TARGET_P95_MS = 2000;
const PASSWORD = 'TestPass123';
const RUN = Date.now().toString(36);

const log = (...args) => console.error(...args);

// Five kinds of report, used for the seed data.
const REPORT_KINDS = [
    { title: 'Tap leaking in washroom', description: 'The sink tap in the washroom is leaking and the drain is blocked', category: 'PLUMBING' },
    { title: 'Lights not working', description: 'The ceiling lights and the power socket switch are dead', category: 'ELECTRICAL' },
    { title: 'Wi-Fi is down', description: 'The internet connection in the lab keeps dropping and the projector cannot connect', category: 'NETWORK_IT' },
    { title: 'Broken desk', description: 'The desk leg wobbles and the table is unsafe to use', category: 'FURNITURE' },
    { title: 'Dustbin overflowing', description: 'The dustbin in the corridor is full and the floor is dirty', category: 'CLEANING' },
];

const auth = (token) => ({ Authorization: `Bearer ${token}` });

async function json(method, path, { token, body } = {}) {
    const headers = token ? auth(token) : {};
    if (body) headers['Content-Type'] = 'application/json';
    const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { /* not JSON */ }
    return { status: res.status, data };
}

function reportForm(kind, suffix = '') {
    const form = new FormData();
    form.append('title', kind.title + suffix);
    form.append('description', kind.description);
    form.append('building', 'Block A');
    form.append('floor', '2');
    form.append('room', '204');
    form.append('category', kind.category);
    return form;
}

async function submitReport(token, kind, suffix) {
    const res = await fetch(BASE + '/api/tickets', { method: 'POST', headers: auth(token), body: reportForm(kind, suffix) });
    await res.arrayBuffer();
    return res.status;
}

function percentile(sortedMs, p) {
    if (sortedMs.length === 0) return 0;
    const index = Math.max(0, Math.ceil((p / 100) * sortedMs.length) - 1);
    return sortedMs[index];
}

const round = (value, digits = 1) => Math.round(value * 10 ** digits) / 10 ** digits;

// One virtual user: sends `count` requests one after another and records each time.
async function virtualUser(count, makeRequest) {
    const times = [];
    let errors = 0;
    for (let i = 0; i < count; i++) {
        const started = performance.now();
        try {
            const status = await makeRequest(i);
            if (status >= 400) errors++;
        } catch {
            errors++;
        }
        times.push(performance.now() - started);
    }
    return { times, errors };
}

async function runScenario(users, scenario) {
    const wallStart = performance.now();
    const results = await Promise.all(
        Array.from({ length: users }, (_, u) => virtualUser(REQUESTS_PER_USER, (i) => scenario.request(u, i))),
    );
    const seconds = (performance.now() - wallStart) / 1000;
    const times = results.flatMap((r) => r.times).sort((a, b) => a - b);
    const errors = results.reduce((sum, r) => sum + r.errors, 0);
    const p95 = percentile(times, 95);
    return {
        users,
        scenario: scenario.name,
        requests: times.length,
        p50Ms: round(percentile(times, 50)),
        p95Ms: round(p95),
        maxMs: round(times[times.length - 1] || 0),
        requestsPerSecond: round(times.length / seconds),
        errorRatePercent: round((errors / times.length) * 100),
        p95WithinTarget: p95 <= TARGET_P95_MS,
    };
}

async function prepare() {
    if (!ADMIN_PASSWORD) throw new Error('Set ADMIN_PASSWORD first.');
    const admin = await json('POST', '/api/auth/login', { body: { email: ADMIN_EMAIL, password: ADMIN_PASSWORD } });
    if (admin.status !== 200) throw new Error(`Admin login failed (${admin.status}). Is the backend running?`);

    log(`Registering ${STUDENTS} students...`);
    const students = [];
    for (let i = 0; i < STUDENTS; i++) {
        const email = `load.${RUN}.${i}@example.edu`;
        const reg = await json('POST', '/api/auth/register', {
            body: { fullName: `Load Student ${i}`, email, password: PASSWORD, studentId: `26${1000 + i}`, program: 'BSSE', semester: 4 },
        });
        if (reg.status !== 201) throw new Error(`Register failed for ${email} (${reg.status})`);
        const login = await json('POST', '/api/auth/login', { body: { email, password: PASSWORD } });
        students.push({ email, token: login.data.token, ticketIds: [] });
    }

    log(`Seeding ${SEED_TICKETS} tickets...`);
    for (let t = 0; t < SEED_TICKETS; t++) {
        const student = students[t % students.length];
        const res = await fetch(BASE + '/api/tickets', {
            method: 'POST', headers: auth(student.token), body: reportForm(REPORT_KINDS[t % REPORT_KINDS.length], ` ${t}`),
        });
        const body = await res.json();
        if (res.status !== 201) throw new Error(`Seeding failed at ticket ${t} (${res.status})`);
        student.ticketIds.push(body.id);
    }
    return { adminToken: admin.data.token, students };
}

async function main() {
    const { adminToken, students } = await prepare();
    const student = (u) => students[u % students.length];

    const scenarios = [
        { name: 'GET /api/tickets (student list)', request: async (u) => (await json('GET', '/api/tickets', { token: student(u).token })).status },
        {
            name: 'GET /api/tickets/{id} (detail)',
            request: async (u, i) => {
                const s = student(u);
                return (await json('GET', `/api/tickets/${s.ticketIds[i % s.ticketIds.length]}`, { token: s.token })).status;
            },
        },
        { name: 'POST /api/tickets (report)', request: (u, i) => submitReport(student(u).token, REPORT_KINDS[i % REPORT_KINDS.length], ` load ${u}-${i}`) },
        { name: 'POST /api/auth/login (BCrypt)', request: async (u) => (await json('POST', '/api/auth/login', { body: { email: student(u).email, password: PASSWORD } })).status },
        { name: 'GET /api/tickets (admin, all tickets)', request: async () => (await json('GET', '/api/tickets', { token: adminToken })).status },
        { name: 'GET /api/admin/analytics', request: async () => (await json('GET', '/api/admin/analytics', { token: adminToken })).status },
    ];

    const results = [];
    for (const users of LEVELS) {
        for (const scenario of scenarios) {
            log(`${users} user(s): ${scenario.name}`);
            results.push(await runScenario(users, scenario));
        }
    }

    const tickets = await json('GET', '/api/tickets', { token: adminToken });
    console.log(JSON.stringify({
        date: new Date().toISOString(),
        baseUrl: BASE,
        students: STUDENTS,
        seededTickets: SEED_TICKETS,
        ticketsAtEnd: Array.isArray(tickets.data) ? tickets.data.length : null,
        requestsPerUserPerScenario: REQUESTS_PER_USER,
        targetP95Ms: TARGET_P95_MS,
        results,
    }, null, 2));
}

main().catch((err) => {
    console.error(err.message);
    process.exit(1);
});