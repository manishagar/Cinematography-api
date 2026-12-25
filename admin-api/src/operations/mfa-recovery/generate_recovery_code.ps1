$ErrorActionPreference = "Stop"

$randomBytes = New-Object byte[] 16
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$sha256 = [System.Security.Cryptography.SHA256]::Create()

try {
    $rng.GetBytes($randomBytes)

    $recoveryCode = [BitConverter]::ToString(
        $randomBytes
    ).Replace("-", "").ToLowerInvariant()

    $hashBytes = $sha256.ComputeHash(
        [System.Text.Encoding]::UTF8.GetBytes($recoveryCode)
    )

    $codeHash = [BitConverter]::ToString(
        $hashBytes
    ).Replace("-", "").ToLowerInvariant()

    Write-Host ""
    Write-Host "MFA Emergency Recovery"
    Write-Host "----------------------"
    Write-Host "Private Recovery Code: $recoveryCode"
    Write-Host "DBA SHA-256 Hash: $codeHash"
    Write-Host ""
    Write-Host "Keep the recovery code confidential."
}
finally {
    $rng.Dispose()
    $sha256.Dispose()
}