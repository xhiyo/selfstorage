param(
    [Parameter(Mandatory=$true)]
    [string]$ApiBaseUrl
)

$ErrorActionPreference = "Stop"

$trimmed = $ApiBaseUrl.Trim()
if ([string]::IsNullOrWhiteSpace($trimmed)) {
    throw "ApiBaseUrl tidak boleh kosong."
}

if ($trimmed.EndsWith("/")) {
    $trimmed = $trimmed.Substring(0, $trimmed.Length - 1)
}

$configDir = Join-Path $env:USERPROFILE ".selfstorage"
$configFile = Join-Path $configDir "api-base-url.txt"

if (-not (Test-Path $configDir)) {
    New-Item -Path $configDir -ItemType Directory | Out-Null
}

[System.IO.File]::WriteAllText($configFile, $trimmed, [System.Text.Encoding]::ASCII)
Write-Host "API URL tersimpan di: $configFile"
Write-Host "Nilai: $trimmed"
