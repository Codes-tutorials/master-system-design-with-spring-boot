$baseUrl = "http://localhost:8082/api/flashsale"

Write-Host "Initializing..."
try {
    $initResponse = Invoke-RestMethod -Uri "$baseUrl/init" -Method Post
    Write-Host $initResponse
} catch {
    Write-Error "Failed to initialize. Is the server running?"
    exit
}

$productId = 1
if ($initResponse -match "Product ID: (\d+)") {
    $productId = $matches[1]
}

Write-Host "Starting load test for Product $productId..."

# Load .NET Http assembly if needed (usually available)
Add-Type -AssemblyName System.Net.Http

$client = New-Object System.Net.Http.HttpClient
$tasks = @()

$totalUsers = 150
Write-Host "Sending $totalUsers concurrent requests..."

$startTime = Get-Date

for ($i = 1; $i -le $totalUsers; $i++) {
    $url = "${baseUrl}/buy/${productId}?userId=${i}"
    if ($i -eq 1) { Write-Host "DEBUG: First URL is '$url'" }
    # PostAsync takes Uri and HttpContent. passing $null for content.
    $task = $client.PostAsync($url, $null)
    $tasks += $task
}

Write-Host "Waiting for responses..."
try {
    [System.Threading.Tasks.Task]::WaitAll($tasks)
} catch {
    Write-Host "Some tasks failed: $_"
}

$success = 0
$fail = 0
$busy = 0
$other = 0

foreach ($t in $tasks) {
    if ($t.Status -eq "RanToCompletion") {
        $content = $t.Result.Content.ReadAsStringAsync().Result
        if ($content -eq "Order Processing") { $success++ }
        elseif ($content -eq "Out of Stock") { $fail++ }
        elseif ($content -eq "System Busy") { $busy++ }
        else { 
            if ($other -lt 5) {
                Write-Host "Other response: $content"
            }
            $other++
        }
    } else {
        if ($other -lt 5) {
            Write-Host "Task Status: $($t.Status)"
            if ($t.Exception) {
                Write-Host "Exception: $($t.Exception.InnerException.Message)"
            }
        }
        $other++
    }
}

$endTime = Get-Date
$duration = $endTime - $startTime

Write-Host "--------------------------------"
Write-Host "Test Completed in $($duration.TotalSeconds) seconds."
Write-Host "Total Requests: $totalUsers"
Write-Host "Success (Order Processing): $success"
Write-Host "Out of Stock: $fail"
Write-Host "System Busy: $busy"
Write-Host "Other/Errors: $other"
Write-Host "--------------------------------"
