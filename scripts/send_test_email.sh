#!/bin/bash

if [ -z "$1" ]; then
    echo "Usage: ./send_test_email.sh <to_email>"
    exit 1
fi

TO_EMAIL=$1

echo "Sending test email to: $TO_EMAIL"

curl -X POST http://localhost:8080/api/v1/debug/send-email \
     -H "Content-Type: application/json" \
     -d "{\"email\": \"$TO_EMAIL\"}"

echo -e "\nDone."
