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

$targetFile = Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) "api-base-url.txt"
[System.IO.File]::WriteAllText($targetFile, $trimmed, [System.Text.Encoding]::ASCII)

Write-Host "Default API URL installer disimpan di: $targetFile"
Write-Host "Nilai: $trimmed"
