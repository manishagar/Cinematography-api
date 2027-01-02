param([string]$BaseUrl="https://localhost:8083")
$ErrorActionPreference="Stop"
& "$PSScriptRoot/notification-regression.ps1" -BaseUrl $BaseUrl
$headers=@{"X-Notification-Management-Key"=$env:NOTIFICATION_MANAGEMENT_KEY}
foreach($path in @("/internal/notifications/trends","/internal/notifications/rules/conditions")) {
 $r=Invoke-WebRequest -Uri "$BaseUrl$path" -Headers $headers -UseBasicParsing
 if($r.StatusCode -ne 200){throw "Failed $path"}; Write-Host "PASS $path"
}
