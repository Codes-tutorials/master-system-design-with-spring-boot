$baseUrl = "http://localhost:8081/api/auth"

# 1. Register
$registerBody = @{
    fullName = "John Doe"
    username = "johndoe"
    password = "password123"
} | ConvertTo-Json

Write-Host "Registering User..."
try {
    $registerResponse = Invoke-RestMethod -Uri "$baseUrl/register" -Method Post -Body $registerBody -ContentType "application/json"
    Write-Host "Registration Successful!"
    Write-Host "Token: $($registerResponse.token)"
} catch {
    Write-Host "Registration Failed: $_"
    exit
}

# 2. Login
$loginBody = @{
    username = "johndoe"
    password = "password123"
} | ConvertTo-Json

Write-Host "`nLogging in..."
try {
    $loginResponse = Invoke-RestMethod -Uri "$baseUrl/login" -Method Post -Body $loginBody -ContentType "application/json"
    Write-Host "Login Successful!"
    Write-Host "Token: $($loginResponse.token)"
} catch {
    Write-Host "Login Failed: $_"
    exit
}
