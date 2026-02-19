const http = require('http');

async function request(path, method, body) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: 'localhost',
            port: 8080,
            path: path,
            method: method,
            headers: {
                'Content-Type': 'application/json',
                'Content-Length': body.length
            }
        };

        const req = http.request(options, (res) => {
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => resolve({ status: res.statusCode, body: data }));
        });

        req.on('error', (e) => reject(e));
        req.write(body);
        req.end();
    });
}

async function run() {
    const email = `test_${Date.now()}@example.com`;
    const password = 'password123';

    console.log(`1. Registering ${email}...`);
    const regBody = JSON.stringify({ email, password, firstName: 'Test', lastName: 'User' });
    const regRes = await request('/api/v1/auth/register', 'POST', regBody);
    console.log(`Register Status: ${regRes.status}`);
    console.log(`Register Body: ${regRes.body}`);

    if (regRes.status !== 200) process.exit(1);

    console.log(`2. Logging in...`);
    const loginBody = JSON.stringify({ email, password });
    const loginRes = await request('/api/v1/auth/login', 'POST', loginBody);
    console.log(`Login Status: ${loginRes.status}`);
    console.log(`Login Body: ${loginRes.body}`);
}

run().catch(console.error);
