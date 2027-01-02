param([string]$BaseUrl="https://localhost:8083")
$ErrorActionPreference="Stop"
if (!$env:NOTIFICATION_INTERNAL_KEY -or !$env:NOTIFICATION_MANAGEMENT_KEY) {throw "Set both keys in environment"}
function Check($path,$headers,$expected) {
 try {$r=Invoke-WebRequest -Uri "$BaseUrl$path" -Headers $headers -UseBasicParsing; $actual=[int]$r.StatusCode} catch {if (!$_.Exception.Response){throw}; $actual=[int]$_.Exception.Response.StatusCode}
 if($actual -ne $expected){throw "$path expected $expected got $actual"}; Write-Host "PASS $path $actual"
}
$d=@{"X-Notification-Key"=$env:NOTIFICATION_INTERNAL_KEY}; $m=@{"X-Notification-Management-Key"=$env:NOTIFICATION_MANAGEMENT_KEY}
Check "/actuator/health" @{} 200
Check "/internal/notifications/templates" @{} 401
Check "/internal/notifications/templates" $d 403
Check "/internal/notifications/queue/list" $d 403
Check "/internal/notifications/templates" $m 200
Check "/internal/notifications/operations/readiness" $m 200
Check "/internal/notifications/templates/LOGIN_SUCCESS/versions" $m 200

Check "/internal/notifications/rules" $m 200
Check "/internal/notifications/history/audit?page=0" $m 200
Check "/internal/notifications/queue/list?page=0" $m 200
Check "/internal/notifications/operations/statistics" $m 200
Check "/internal/notifications/operations/retry-diagnostics" $m 200
Check "/internal/notifications/templates/LOGIN_SUCCESS/versions" $d 403
