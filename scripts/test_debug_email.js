const http = require('http');

async function run() {
    console.log("1. Sending Test Email via Debug Endpoint...");
    const email = "manual_test@example.com";

    // POST /api/v1/debug/send-email { "email": "..." }
    // No auth needed for this debug endpoint if security config allows (Wait, security might block it!)
    // Assuming debug endpoint is public or we need cookie. 
    // Let's try without cookie first, if 401/403 then login.

    let res = await request('/api/v1/debug/send-email', 'POST', JSON.stringify({ email }));

    if (res.status === 401 || res.status === 403) {
        console.log("   Debug endpoint requires auth. Logging in...");
        const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
        const cookies = loginRes.headers['set-cookie'] || [];
        if (loginRes.status !== 200) {
            // register
            const regEmail = `debug_user_${Date.now()}@example.com`;
            const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email: regEmail, password: 'password123', firstName: 'Debug', lastName: 'User' }));
            const regCookies = regRes.headers['set-cookie'] || [];
            res = await request('/api/v1/debug/send-email', 'POST', JSON.stringify({ email }), regCookies);
        } else {
            res = await request('/api/v1/debug/send-email', 'POST', JSON.stringify({ email }), cookies);
        }
    }

    if (res.status !== 200) {
        console.error(`❌ Failed to send email: ${res.status} - ${res.body}`);
        process.exit(1);
    }
    console.log("   Endpoint returned 200 OK.");

    console.log("2. Checking MailHog...");
    const mhRes = await request('/api/v2/messages', 'GET', null, [], 8025);
    if (mhRes.status !== 200) {
        console.error("❌ Failed to contact MailHog API");
        process.exit(1);
    }

    const messages = JSON.parse(mhRes.body);
    const found = messages.items.find(m =>
        m.Content.Headers.Subject[0] === "Manual Test" &&
        m.Content.Headers.To[0].includes(email)
    );

    if (found) {
        console.log("✅ SUCCESS: Manual Test Email found in MailHog!");
    } else {
        console.error("❌ Failed: Email not found in MailHog.");
        process.exit(1);
    }
}

function request(path, method, body, cookies = [], port = 8080) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: 'localhost',
            port: port,
            path: path,
            method: method,
            headers: {
                'Content-Type': 'application/json',
                'Cookie': cookies.join('; ')
            }
        };
        if (body) options.headers['Content-Length'] = Buffer.byteLength(body);

        const req = http.request(options, (res) => {
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => resolve({ status: res.statusCode, body: data, headers: res.headers }));
        });
        req.on('error', reject);
        if (body) req.write(body);
        req.end();
    });
}

run().catch(console.error);
