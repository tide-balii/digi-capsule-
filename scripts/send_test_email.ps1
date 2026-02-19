param (
    [Parameter(Mandatory=$true)]
    [string]$ToEmail
)

$ErrorActionPreference = "Stop"

Write-Host "Sending test email to: $ToEmail"

# Call the debug endpoint
try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/debug/send-email" -Method Post -Body (@{ email = $ToEmail } | ConvertTo-Json) -ContentType "application/json"
    Write-Host "✅ Success: $($response)"
} catch {
    Write-Host "❌ Error sending email:"
    Write-Host $_.Exception.Message
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        Write-Host "Response Body: $($reader.ReadToEnd())"
    }
}
