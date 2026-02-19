const http = require('http');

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

        if (body) {
            options.headers['Content-Length'] = body.length;
        }

        const req = http.request(options, (res) => {
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => resolve({
                status: res.statusCode,
                body: data,
                headers: res.headers
            }));
        });

        req.on('error', (e) => reject(e));
        if (body) req.write(body);
        req.end();
    });
}

async function run() {
    console.log('1. Checking Session (Unauthenticated)...');
    const res1 = await request('/api/v1/auth/session', 'GET');
    console.log(`Status: ${res1.status}`);
    console.log(`Body: ${res1.body}`);

    if (res1.status === 401 && res1.body.includes('{')) {
        console.log('PASS: 401 returns JSON');
    } else {
        console.log('FAIL: 401 did not return JSON or wrong status');
    }

    const email = `session_test_${Date.now()}@example.com`;
    const password = 'password123';
    console.log(`\n2. Registering ${email}...`);
    const regRes = await request('/api/v1/auth/register', 'POST', JSON.stringify({ email, password, firstName: 'Test', lastName: 'User' }));

    // Login to get cookies (register also sets them but let's be sure)
    console.log(`\n3. Logging in...`);
    const loginRes = await request('/api/v1/auth/login', 'POST', JSON.stringify({ email, password }));

    const cookies = loginRes.headers['set-cookie'] || [];
    console.log('Cookies received:', cookies);

    console.log('\n4. Checking Session (Authenticated)...');
    const res2 = await request('/api/v1/auth/session', 'GET', null, cookies);
    console.log(`Status: ${res2.status}`);
    console.log(`Body: ${res2.body}`);

    if (res2.status === 200 && res2.body.includes(email)) {
        console.log('PASS: Authenticated session verified');
    } else {
        console.log('FAIL: Session check failed');
        process.exit(1);
    }
}

run().catch(console.error);
