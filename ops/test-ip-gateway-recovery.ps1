param([Parameter(Mandatory)][uri]$GatewayUrl,[Parameter(Mandatory)][string]$AllowedIp,[Parameter(Mandatory)][string]$BlockedIp,[Parameter(Mandatory)][string]$SqlInstance,[Parameter(Mandatory)][switch]$IsolatedDevConfirmed)
$ErrorActionPreference='Stop'
if (!$IsolatedDevConfirmed -or $GatewayUrl.Scheme -ne 'https' -or $GatewayUrl.AbsolutePath -ne '/admin/users/admin/authentication/ip-enforcement-readiness' -or $GatewayUrl.Query) { throw 'Use isolated DEV HTTPS gateway readiness URL' }
if ($AllowedIp -eq $BlockedIp) { throw 'Two distinct local source addresses required' }
foreach ($ip in @($AllowedIp,$BlockedIp)) { if (!(Get-NetIPAddress -IPAddress $ip -ErrorAction SilentlyContinue)) { throw "Address not assigned locally: $ip" } }
function Sql([string]$query) {
 & sqlcmd -S $SqlInstance -E -C -d CinematographyDB_IPRecoveryTest -b -Q $query
 if ($LASTEXITCODE -ne 0) { throw 'SQL command failed' }
}
function Check([string]$ip,[int]$expected,[string]$spoof='') {
 $argsList=@('--silent','--show-error','--max-time','15','--interface',$ip,'--output','NUL','--write-out','%{http_code}')
 if ($spoof) { $argsList+=@('-H',"X-Client-IP: $spoof",'-H',"X-Forwarded-For: $spoof") }
 $code=& curl.exe @argsList $GatewayUrl.AbsoluteUri
 if ($LASTEXITCODE -ne 0 -or "$code" -ne "$expected") { throw "Expected $expected from $ip; got $code" }
 Write-Host "PASS: $ip -> $code"
}
$guard="SET XACT_ABORT ON; IF DB_NAME() <> 'CinematographyDB_IPRecoveryTest' THROW 50001,'Wrong database',1;"
# No credentials sent: allowed requests must reach the normal authentication rejection.
$baseline=401
Sql "$guard IF NOT EXISTS (SELECT 1 FROM dbo.authentication_settings WHERE settings_id=1 AND ip_access_enabled=0 AND ip_access_mode='BLOCK_LIST') THROW 50002,'Expected disabled BLOCK_LIST',1;"
Check $AllowedIp $baseline
Check $BlockedIp $baseline
try {
 Sql "$guard UPDATE dbo.authentication_settings SET ip_access_enabled=1,settings_version=settings_version+1 WHERE settings_id=1 AND ip_access_enabled=0; IF @@ROWCOUNT<>1 THROW 50003,'Enable failed',1;"
 Read-Host 'Wait for configured policy cache refresh, then press Enter'
 Check $AllowedIp $baseline
 Check $BlockedIp 403
 Check $BlockedIp 403 $AllowedIp
} finally {
 Sql "$guard UPDATE dbo.authentication_settings SET ip_access_enabled=0,settings_version=settings_version+1 WHERE settings_id=1 AND ip_access_enabled=1;"
}
Read-Host 'Wait for policy cache refresh, then press Enter'
Check $AllowedIp $baseline
Check $BlockedIp $baseline
Write-Host 'PASS: observed gateway denial and restoration in isolated DEV; review gateway logs before certifying.'
