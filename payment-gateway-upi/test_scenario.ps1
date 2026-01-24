$baseUrl = "http://localhost:8081/api"

function Get-Token {
    param (
        [string]$username,
        [string]$password,
        [string]$fullName
    )

    $loginBody = @{
        username = $username
        password = $password
    } | ConvertTo-Json

    try {
        Write-Host "Attempting to login as $username..."
        $response = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -Body $loginBody -ContentType "application/json"
        Write-Host "Login Successful for $username"
        return $response.token
    } catch {
        Write-Host "Login failed, attempting to register $username..."
        $registerBody = @{
            fullName = $fullName
            username = $username
            password = $password
        } | ConvertTo-Json

        try {
            $response = Invoke-RestMethod -Uri "$baseUrl/auth/register" -Method Post -Body $registerBody -ContentType "application/json"
            Write-Host "Registration Successful for $username"
            return $response.token
        } catch {
            Write-Host "Registration Failed for $username : $_"
            exit
        }
    }
}

# 1. Setup Users
$user1Token = Get-Token -username "user1" -password "pass123" -fullName "User One"
$user2Token = Get-Token -username "user2" -password "pass123" -fullName "User Two"

$headers1 = @{ Authorization = "Bearer $user1Token" }
$headers2 = @{ Authorization = "Bearer $user2Token" }

# 2. Link Bank Accounts
function Link-Bank {
    param (
        [string]$token,
        [string]$bankName,
        [string]$upiPin
    )
    $headers = @{ Authorization = "Bearer $token" }
    $body = @{
        bankName = $bankName
        upiPin = $upiPin
    } | ConvertTo-Json

    try {
        $response = Invoke-RestMethod -Uri "$baseUrl/bank/link" -Method Post -Headers $headers -Body $body -ContentType "application/json"
        Write-Host "Bank Linked: $($response.bankName) - Balance: $($response.balance)"
    } catch {
        Write-Host "Bank Link Failed (might be already linked): $_"
    }
}

Write-Host "`nLinking Banks..."
Link-Bank -token $user1Token -bankName "HDFC" -upiPin "1234"
Link-Bank -token $user2Token -bankName "SBI" -upiPin "5678"

# 3. Perform Transaction (User1 -> User2)
Write-Host "`nInitiating Transaction (User1 -> User2)..."
$txBody = @{
    receiverUpiId = "user2@upi"
    amount = 500
    upiPin = "1234"
    description = "Lunch Money"
} | ConvertTo-Json

try {
    $txResponse = Invoke-RestMethod -Uri "$baseUrl/upi/pay" -Method Post -Headers $headers1 -Body $txBody -ContentType "application/json"
    Write-Host "Transaction Status: $($txResponse.status)"
    Write-Host "Transaction ID: $($txResponse.transactionId)"
} catch {
    Write-Host "Transaction Failed: $_"
}

# 4. Check History for User 1
Write-Host "`nChecking History for User 1..."
try {
    $history = Invoke-RestMethod -Uri "$baseUrl/upi/history" -Method Get -Headers $headers1
    $history | Format-Table -Property transactionId, amount, status, description, timestamp
} catch {
    Write-Host "Failed to fetch history: $_"
}
