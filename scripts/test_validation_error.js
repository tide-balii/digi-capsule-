const http = require('http');

async function run() {
    console.log("1. Logging in...");
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
    let cookies = loginRes.headers['set-cookie'] || [];

    if (loginRes.status !== 200) {
        // Register new
        const email = `val_test_${Date.now()}@example.com`;
        const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password: 'password123', firstName: 'Val', lastName: 'Test' }));
        cookies = regRes.headers['set-cookie'] || [];
        console.log(`   Registered ${email}`);
    } else {
        console.log("   Logged in.");
    }

    console.log("2. Sending INVALID Capsule Request (Empty Title)...");
    // Invalid request: Empty title, Past date
    const capRes = await request('/api/v1/capsules', 'POST', JSON.stringify({
        title: "",
        bodyText: "Valid body",
        unlockAtUtc: new Date(Date.now() - 10000).toISOString() // Past date
    }), cookies);

    console.log(`   Response Status: ${capRes.status}`);
    console.log(`   Response Body: ${capRes.body}`);

    if (capRes.status === 500) {
        console.log("✅ Reproduced: 500 Internal Server Error received for validation failure.");
    } else if (capRes.status === 400) {
        console.log("❌ Failed to Reproduce: Received 400 Bad Request (This is the desired behavior).");
    } else {
        console.log(`❓ Unexpected Status: ${capRes.status}`);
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
