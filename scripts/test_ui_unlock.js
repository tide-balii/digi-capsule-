const http = require('http');

async function run() {
    console.log("1. Logging in...");
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email: 'test_1717657667@example.com', password: 'password123' }));
    let cookies = loginRes.headers['set-cookie'] || [];

    if (loginRes.status !== 200) {
        // Register new
        const email = `ui_test_${Date.now()}@example.com`;
        const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password: 'password123', firstName: 'UI', lastName: 'Test' }));
        cookies = regRes.headers['set-cookie'] || [];
        console.log(`   Registered ${email}`);
    } else {
        console.log("   Logged in.");
    }

    console.log("2. Creating Capsule...");
    const capRes = await request('/api/v1/capsules', 'POST', JSON.stringify({
        title: "UI Unlock Test",
        bodyText: "Testing token return.",
        unlockAtUtc: new Date(Date.now() + 60000).toISOString() // Locked for 1 min
    }), cookies);

    if (capRes.status !== 201 && capRes.status !== 200) {
        console.error("Failed to create capsule:", capRes.body);
        return;
    }
    const capsule = JSON.parse(capRes.body);
    console.log(`   Capsule created: ${capsule.id}`);

    console.log("3. Creating Unlock Link...");
    const linkRes = await request(`/api/v1/capsules/${capsule.id}/unlock-link`, 'POST', JSON.stringify({
        recipientEmail: "ui_recipient@example.com"
    }), cookies);

    if (linkRes.status !== 200) {
        console.error("Failed to create link:", linkRes.body);
        return;
    }

    const linkData = JSON.parse(linkRes.body);
    console.log("   Link Response Keys:", Object.keys(linkData));

    if (!linkData.token) {
        console.error("❌ FAILED: 'token' field is MISSING in response!");
        console.log("   Body:", linkRes.body);
        process.exit(1);
    }

    console.log(`✅ SUCCESS: 'token' field is present: ${linkData.token}`);

    // safe check token validity
    console.log("4. Verifying Token Validity (expect 403 Forbidden because it is locked)...");
    const redeemRes = await request(`/api/v1/unlock?token=${linkData.token}`, 'GET');
    console.log(`   Redeem Status: ${redeemRes.status}`);

    if (redeemRes.status === 403) {
        console.log("✅ Token valid and capsule locked (as expected).");
    } else if (redeemRes.status === 200) {
        console.log("✅ Token valid and capsule unlocked.");
    } else {
        console.error(`❌ Token verification failed. Status: ${redeemRes.status}`);
        process.exit(1);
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
