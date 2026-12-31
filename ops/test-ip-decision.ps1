param([Parameter(Mandatory=$true)][string]$AllowedIp,[Parameter(Mandatory=$true)][string]$BlockedIp,[string]$BaseUrl="https://localhost:8081",[switch]$PolicyEnabled)
$ErrorActionPreference='Stop'
if ($PSVersionTable.PSVersion.Major -lt 7) { throw 'PowerShell 7 required' }
if ($BaseUrl -notmatch '^https://') { throw 'HTTPS required' }
if (!$env:IP_INTERNAL_KEY -or $env:IP_INTERNAL_KEY.Length -lt 32) { throw 'Set IP_INTERNAL_KEY first' }
function Check($ip,$key,$expected) {
  $r=Invoke-WebRequest -Uri "$BaseUrl/internal/ip/decision" -Method Post -Headers @{'X-IP-Key'=$key;'X-Decision-IP'=$ip} -SkipHttpErrorCheck
  if ([int]$r.StatusCode -ne $expected) { throw "Expected $expected, received $($r.StatusCode)" }
  Write-Host "PASS: $ip -> $expected"
}
Check $AllowedIp 'invalid' 403
Check '999.999.999.999' $env:IP_INTERNAL_KEY 400
Check $AllowedIp $env:IP_INTERNAL_KEY 204
if ($PolicyEnabled) { Check $BlockedIp $env:IP_INTERNAL_KEY 403 } else { Check $BlockedIp $env:IP_INTERNAL_KEY 204 }
Write-Host "Internal API checks only; gateway enforcement and recovery are not certified."
