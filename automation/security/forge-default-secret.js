// Reproduces defect D-21: admin tokens can be forged when JWT_SECRET is not set.
// The script signs HS256 tokens with the fallback secret that is public in application.properties
// and calls two admin endpoints with them. On a safe backend every call answers 401.
//
// Start the backend WITHOUT JWT_SECRET (the default run command), then:
//   node security/forge-default-secret.js
// Optional: CAMPUSFIX_URL.

const crypto = require('crypto');

const BASE = process.env.CAMPUSFIX_URL || 'http://localhost:8080';
const FALLBACK_SECRET = 'dev-only-secret-change-me-dev-only-secret-0123456789'; // application.properties

function forge(sub, role) {
    const b64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
    const now = Math.floor(Date.now() / 1000);
    const headerAndPayload = `${b64({ alg: 'HS256', typ: 'JWT' })}.${b64({ sub: String(sub), role, iat: now, exp: now + 3600 })}`;
    const signature = crypto.createHmac('sha256', FALLBACK_SECRET).update(headerAndPayload).digest('base64url');
    return `${headerAndPayload}.${signature}`;
}

async function status(path, token) {
    const res = await fetch(BASE + path, { headers: { Authorization: `Bearer ${token}`, Accept: 'application/json' } });
    return res.status;
}

async function main() {
    const cases = [
        { label: 'ADMIN token for user id 1', token: forge(1, 'ADMIN') },
        { label: 'ADMIN token for user id 99999999 (does not exist)', token: forge(99999999, 'ADMIN') },
    ];
    let accepted = 0;
    for (const c of cases) {
        for (const path of ['/api/admin/analytics', '/api/admin/staff']) {
            const code = await status(path, c.token);
            if (code === 200) accepted++;
            console.log(`${c.label} -> GET ${path}: HTTP ${code}`);
        }
    }
    console.log(accepted > 0
        ? `\nVULNERABLE (D-21): ${accepted} forged request(s) were accepted.`
        : '\nOK: every forged token was refused (401).');
    process.exit(accepted > 0 ? 1 : 0);
}

main().catch((err) => {
    console.error(`Could not reach ${BASE}: ${err.message}`);
    process.exit(2);
});