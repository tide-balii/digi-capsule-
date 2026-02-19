const http = require('http');

const API_PORT = 8080;
const MAILHOG_PORT = 8025;
const HOST = 'localhost';

const delay = ms => new Promise(resolve => setTimeout(resolve, ms));

async function request(path, method, body, cookies = [], port = API_PORT) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: HOST,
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
            res.on('data', chunk => data += chunk);
            res.on('end', () => resolve({ status: res.statusCode, body: data, headers: res.headers }));
        });
        req.on('error', reject);
        if (body) req.write(body);
        req.end();
    });
}

async function run() {
    console.log("🚀 Starting E2E Verification...");
    const timestamp = Date.now();
    const email = `qa_user_${timestamp}@example.com`;
    const password = 'password123';
    let cookies = [];

    // 1. Auth: Register
    console.log("\n🔹 Step 1: Authentication");
    process.stdout.write(`   Registering ${email}... `);
    let res = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password, firstName: 'QA', lastName: 'User' }));
    if (res.status === 200 || res.status === 201) {
        console.log("✅ OK");
        cookies = res.headers['set-cookie'] || [];
    } else {
        console.log("❌ FAIL", res.status, res.body);
        process.exit(1);
    }

    // 2. Auth: Login
    process.stdout.write("   Logging in... ");
    res = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email, password }));
    if (res.status === 200) {
        console.log("✅ OK");
        cookies = res.headers['set-cookie'] || [];
    } else {
        console.log("❌ FAIL", res.status, res.body);
        process.exit(1);
    }

    // 3. Capsule: Create
    console.log("\n🔹 Step 2: Capsule Creation");
    const unlockTime = new Date(Date.now() + 5000).toISOString(); // Unlock in 5s
    process.stdout.write("   Creating capsule (unlocks in 5s)... ");
    const capsuleData = {
        title: `QA Capsule ${timestamp}`,
        bodyText: "This is a QA test message.",
        unlockAtUtc: unlockTime
    };
    res = await request('/api/v1/capsules', 'POST', JSON.stringify(capsuleData), cookies);
    if (res.status === 201) {
        console.log("✅ OK");
    } else {
        console.log("❌ FAIL", res.status, res.body);
        process.exit(1);
    }
    const capsule = JSON.parse(res.body);
    const capsuleId = capsule.id;
    console.log(`   Capsule ID: ${capsuleId}`);

    // 4. Unlock Link: Generate
    console.log("\n🔹 Step 3: Unlock Link");
    process.stdout.write("   Generating unlock link... ");
    res = await request(`/api/v1/capsules/${capsuleId}/unlock-link`, 'POST', JSON.stringify({}), cookies);
    if (res.status === 200) {
        console.log("✅ OK");
    } else {
        console.log("❌ FAIL", res.status, res.body);
        process.exit(1);
    }
    const linkData = JSON.parse(res.body);
    const token = linkData.token;

    // 5. Access Control: Locked
    process.stdout.write("   Verifying LOCKED state (immediate access)... ");
    res = await request(`/api/v1/unlock?token=${token}`, 'GET');
    if (res.status === 403) {
        console.log("✅ OK (403 Forbidden)");
    } else {
        console.log(`❌ FAIL (Expected 403, got ${res.status})`);
        process.exit(1);
    }

    // 6. Access Control: Unlocked
    console.log("\n🔹 Step 4: Waiting for Unlock...");
    process.stdout.write("   Waiting 6s... ");
    await delay(6000);
    console.log("Done.");

    process.stdout.write("   Verifying UNLOCKED state... ");
    res = await request(`/api/v1/unlock?token=${token}`, 'GET');
    if (res.status === 200) {
        console.log("✅ OK (200 OK)");
        if (!res.body.includes("This is a QA test message")) {
            console.log("❌ FAIL (Content mismatch)");
            console.log("Received:", res.body);
            process.exit(1);
        }
    } else {
        console.log(`❌ FAIL (Expected 200, got ${res.status})`);
        process.exit(1);
    }

    // 7. Email Verification
    // Wait for scheduler cycle (might take up to 60s, but we waited 6s already)
    // We configured email for owner delivery
    console.log("\n🔹 Step 5: Email Verification");
    console.log("   Waiting up to 60s for scheduler...");
    let emailFound = false;
    for (let i = 0; i < 12; i++) {
        process.stdout.write(".");
        await delay(5000);
        res = await request('/api/v2/messages', 'GET', null, [], MAILHOG_PORT);
        if (res.status === 200) {
            const messages = JSON.parse(res.body);
            const found = messages.items.find(m =>
                m.Content.Headers.Subject[0].includes(`QA Capsule ${timestamp}`) &&
                m.Content.Headers.To[0].includes(email)
            );
            if (found) {
                console.log("\n   ✅ Email found in MailHog!");
                emailFound = true;
                break;
            }
        }
    }

    if (!emailFound) {
        console.log("\n❌ FAIL: Email not found in MailHog after 60s.");
        process.exit(1);
    }

    console.log("\n✅✅✅ TEST SUITE PASSED ✅✅✅");
}

run().catch(err => {
    console.error("\n❌ FATAL ERROR:", err);
    process.exit(1);
});
