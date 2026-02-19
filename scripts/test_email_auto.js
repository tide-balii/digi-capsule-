const http = require('http');

async function run() {
    console.log("1. Logging in...");
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
    let cookies = loginRes.headers['set-cookie'] || [];

    if (loginRes.status !== 200) {
        // Register new
        const email = `auto_email_${Date.now()}@example.com`;
        const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password: 'password123', firstName: 'Auto', lastName: 'Email' }));
        cookies = regRes.headers['set-cookie'] || [];
        console.log(`   Registered ${email}`);
    } else {
        console.log("   Logged in.");
    }

    // 2. Create Capsule with Unlock Time = Now + 10s
    // (Scheduler runs every 60s, so we might need to wait 60s+. Let's set unlock to 5s from now)
    const unlockTime = new Date(Date.now() + 5000).toISOString();
    console.log(`2. Creating capsule triggering at ${unlockTime}`);

    const capRes = await request('/api/v1/capsules', 'POST', JSON.stringify({
        title: "Auto Email Test",
        bodyText: "This should trigger an email to the creator.",
        unlockAtUtc: unlockTime
    }), cookies);

    if (capRes.status !== 200 && capRes.status !== 201) {
        console.error('Failed to create capsule:', capRes.body);
        return;
    }
    const capsule = JSON.parse(capRes.body);
    console.log(`   Capsule created: ${capsule.id}`);

    // 3. We do NOT create an unlock link manually. The backend should have created a self-delivery.

    // 4. Wait for Scheduler
    console.log("3. Waiting for scheduler (up to 70s)...");

    // Check MailHog every 10s
    for (let i = 0; i < 8; i++) {
        await new Promise(r => setTimeout(r, 10000));
        process.stdout.write(`   Checking MailHog (${(i + 1) * 10}s)... `);

        const mhRes = await request('/api/v2/messages', 'GET');
        if (mhRes.status === 200) {
            const messages = JSON.parse(mhRes.body);
            const found = messages.items.find(m =>
                m.Content.Headers.Subject[0].includes(capsule.title)
            );

            if (found) {
                console.log("\n✅ SUCCESS: Email found in MailHog!");
                console.log(`   To: ${found.Content.Headers.To[0]}`);
                console.log(`   Subject: ${found.Content.Headers.Subject[0]}`);
                return;
            } else {
                process.stdout.write("No matching email yet.\n");
            }
        }
    }

    console.log("\n❌ Time out: No email found after 80s.");
    process.exit(1);
}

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
                //  console.log("MailHog unreachable.");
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
