const http = require('http');

async function run() {
    console.log("1. Logging in...");
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
    let cookies = loginRes.headers['set-cookie'] || [];

    if (loginRes.status !== 200) {
        // Register new
        const email = `val_valid_${Date.now()}@example.com`;
        const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password: 'password123', firstName: 'Val', lastName: 'Valid' }));
        cookies = regRes.headers['set-cookie'] || [];
        console.log(`   Registered ${email}`);
    } else {
        console.log("   Logged in.");
    }

    console.log("2. Sending VALID Capsule Request...");
    const capRes = await request('/api/v1/capsules', 'POST', JSON.stringify({
        title: "Valid Capsule Title",
        bodyText: "Valid body text content.",
        unlockAtUtc: new Date(Date.now() + 3600000).toISOString() // Future date (+1h)
    }), cookies);

    console.log(`   Response Status: ${capRes.status}`);

    if (capRes.status === 201 || capRes.status === 200) {
        console.log("✅ Verified: Valid capsule created successfully.");
        const cap = JSON.parse(capRes.body);
        console.log(`   Capsule ID: ${cap.id}`);
    } else {
        console.log(`❌ Failed: Expected 201/200 but got ${capRes.status}`);
        console.log(`   Body: ${capRes.body}`);
    }
}

function request(path, method, body, cookies = []) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: 'localhost',
            port: 8080,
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
