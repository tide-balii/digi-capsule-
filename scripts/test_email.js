const http = require('http');

async function run() {
    // 1. Login
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
    let cookies = loginRes.headers['set-cookie'] || [];

    if (loginRes.status !== 200) {
        // Register new
        const email = `email_test_${Date.now()}@example.com`;
        const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password: 'password123', firstName: 'Test', lastName: 'User' }));
        cookies = regRes.headers['set-cookie'] || [];
        console.log(`Registered ${email}`);
    }

    // 2. Create Capsule with Unlock Time = Now + 5s
    const unlockTime = new Date(Date.now() + 5000).toISOString();
    console.log(`Creating capsule triggering at ${unlockTime}`);

    const capRes = await request('/api/v1/capsules', 'POST', JSON.stringify({
        title: "Email Test Capsule",
        bodyText: "This should trigger an email.",
        unlockAtUtc: unlockTime
    }), cookies);

    if (capRes.status !== 200 && capRes.status !== 201) {
        console.error('Failed to create capsule:', capRes.body);
        return;
    }
    const capsule = JSON.parse(capRes.body);
    console.log(`Capsule created: ${capsule.id}`);

    // 3. Create Delivery (Recipient)
    const linkRes = await request(`/api/v1/capsules/${capsule.id}/unlock-link`, 'POST', JSON.stringify({
        recipientEmail: "recipient@example.com",
        ttlHours: 24
    }), cookies);

    console.log(`Unlock Link Response: ${linkRes.status} ${linkRes.body}`);

    if (linkRes.status === 200) {
        console.log("Delivery created (presumably). Waiting for email...");
        const linkData = JSON.parse(linkRes.body);
        const url = linkData.url;
        console.log("Unlock URL:", url);

        // Parse token from URL
        const token = new URL(url).searchParams.get('token');
        console.log("Token:", token);

        // Attempt to redeem
        const urlObj = new URL(url);
        const relativePath = urlObj.pathname + urlObj.search;
        console.log(`Redeeming token at: ${relativePath}`);

        const redeemRes = await request(relativePath, 'GET');
        console.log("Redeem Response:", redeemRes.status);
        if (redeemRes.status !== 200) {
            console.log("Redeem Body:", redeemRes.body);
        } else {
            console.log("Redeem Success!");
        }
    } else {
        console.log("Failed to create delivery/link.");
    }

    // 4. Wait for Scheduler (runs every 10s) and Check MailHog
    console.log("Waiting for scheduler (15s)...");
    await new Promise(r => setTimeout(r, 15000));

    console.log("Checking MailHog for emails...");
    const mhRes = await request('/api/v2/messages', 'GET');

    if (mhRes.status === 200) {
        const messages = JSON.parse(mhRes.body);
        console.log(`MailHog has ${messages.total} messages.`);
        if (messages.total > 0) {
            console.log("Latest email subject:", messages.items[0].Content.Headers.Subject[0]);
            console.log("Latest email to:", messages.items[0].Content.Headers.To[0]);
        } else {
            console.log("No emails found in MailHog.");
        }
    } else {
        console.log("Failed to query MailHog:", mhRes.status, mhRes.body || '');
    }
}

// Helper to handle different ports for MailHog
function request(path, method, body, cookies = []) {
    return new Promise((resolve, reject) => {
        const port = path.startsWith('/api/v2') ? 8025 : 8080;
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

        req.on('error', (e) => {
            if (port === 8025) {
                console.log("MailHog unreachable.");
                resolve({ status: 503, body: 'MailHog not reachable' });
            } else {
                reject(e);
            }
        });

        if (body) req.write(body);
        req.end();
    });
}

run().catch(console.error);
