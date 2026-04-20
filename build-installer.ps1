param(
    [string]$AppName = "SelfStorage",
    [string]$AppVersion = "1.0.0",
    [string]$Vendor = "SelfStorage",
    [string]$IconPath = ""
)

$ErrorActionPreference = "Stop"

function Require-Command {
    param([string]$Name)
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "Command '$Name' tidak ditemukan. Pastikan sudah terpasang dan tersedia di PATH."
    }
}

function Convert-PngToIco {
    param(
        [Parameter(Mandatory=$true)]
        [string]$PngPath,
        [Parameter(Mandatory=$true)]
        [string]$IcoPath
    )

    Add-Type -AssemblyName System.Drawing

    function New-SquarePngBytes {
        param(
            [Parameter(Mandatory=$true)]
            [System.Drawing.Image]$SourceImage,
            [Parameter(Mandatory=$true)]
            [int]$Size
        )

        $bitmap = New-Object System.Drawing.Bitmap($Size, $Size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
        $graphics.Clear([System.Drawing.Color]::Transparent)
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

        $scale = [Math]::Min($Size / $SourceImage.Width, $Size / $SourceImage.Height)
        $drawWidth = [int][Math]::Round($SourceImage.Width * $scale)
        $drawHeight = [int][Math]::Round($SourceImage.Height * $scale)
        $offsetX = [int][Math]::Floor(($Size - $drawWidth) / 2)
        $offsetY = [int][Math]::Floor(($Size - $drawHeight) / 2)

        $graphics.DrawImage($SourceImage, $offsetX, $offsetY, $drawWidth, $drawHeight)

        $memoryStream = New-Object System.IO.MemoryStream
        $bitmap.Save($memoryStream, [System.Drawing.Imaging.ImageFormat]::Png)
        $pngData = $memoryStream.ToArray()

        $memoryStream.Dispose()
        $graphics.Dispose()
        $bitmap.Dispose()

        return $pngData
    }

    $sourceImage = [System.Drawing.Image]::FromFile($PngPath)
    $iconSizes = @(256, 128, 64, 48, 32, 16)
    $entries = New-Object System.Collections.Generic.List[object]

    foreach ($size in $iconSizes) {
        $entryBytes = New-SquarePngBytes -SourceImage $sourceImage -Size $size
        $entries.Add([PSCustomObject]@{
            Size = $size
            Bytes = $entryBytes
        })
    }

    $sourceImage.Dispose()

    $ms = New-Object System.IO.MemoryStream
    $bw = New-Object System.IO.BinaryWriter($ms)

    # ICONDIR
    $bw.Write([UInt16]0)
    $bw.Write([UInt16]1)
    $bw.Write([UInt16]$entries.Count)

    $offset = 6 + (16 * $entries.Count)
    foreach ($entry in $entries) {
        $size = [int]$entry.Size
        $bytes = [byte[]]$entry.Bytes
        if ($size -ge 256) {
            $entryWidthByte = [byte]0
            $entryHeightByte = [byte]0
        } else {
            $entryWidthByte = [byte]$size
            $entryHeightByte = [byte]$size
        }

        $bw.Write($entryWidthByte)
        $bw.Write($entryHeightByte)
        $bw.Write([byte]0)
        $bw.Write([byte]0)
        $bw.Write([UInt16]1)
        $bw.Write([UInt16]32)
        $bw.Write([UInt32]$bytes.Length)
        $bw.Write([UInt32]$offset)

        $offset += $bytes.Length
    }

    foreach ($entry in $entries) {
        $bw.Write([byte[]]$entry.Bytes)
    }

    $bw.Flush()
    [System.IO.File]::WriteAllBytes($IcoPath, $ms.ToArray())
    $bw.Dispose()
    $ms.Dispose()
}

Require-Command "jpackage"

if (-not $env:JAVA_HOME -or -not (Test-Path $env:JAVA_HOME)) {
    $jpackagePath = (Get-Command "jpackage").Source
    $jdkBin = Split-Path -Parent $jpackagePath
    $detectedJavaHome = Split-Path -Parent $jdkBin
    if (Test-Path $detectedJavaHome) {
        $env:JAVA_HOME = $detectedJavaHome
        Write-Host "JAVA_HOME tidak terdeteksi. Menggunakan: $env:JAVA_HOME"
    }
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = Resolve-Path $scriptDir

# Gunakan Maven lokal dari folder tools jika ada, fallback ke mvn di PATH.
$localMaven = Resolve-Path (Join-Path $projectRoot "..\tools\apache-maven-3.9.9\bin\mvn.cmd") -ErrorAction SilentlyContinue
if ($localMaven) {
    $mvnCmd = $localMaven.Path
} else {
    Require-Command "mvn"
    $mvnCmd = "mvn"
}

Push-Location $projectRoot
try {
    Write-Host "[1/4] Build aplikasi (fat jar) dengan Maven..."
    & $mvnCmd clean package -DskipTests
    if ($LASTEXITCODE -ne 0) {
        throw "Build Maven gagal dengan exit code $LASTEXITCODE."
    }

    $targetDir = Join-Path $projectRoot "target"
    $installerInput = Join-Path $targetDir "installer-input"
    $outputDir = Join-Path $projectRoot "dist_release"

    Write-Host "[2/4] Siapkan folder installer input..."
    if (Test-Path $installerInput) {
        Remove-Item $installerInput -Recurse -Force
    }
    New-Item -ItemType Directory -Path $installerInput | Out-Null

    $jar = Get-ChildItem -Path $targetDir -Filter "*.jar" |
        Where-Object { $_.Name -notlike "original-*" } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1

    if (-not $jar) {
        throw "File jar hasil build tidak ditemukan di folder target/."
    }

    Copy-Item $jar.FullName -Destination (Join-Path $installerInput $jar.Name) -Force

    $defaultApiUrlFile = Join-Path $projectRoot "api-base-url.txt"
    if (Test-Path $defaultApiUrlFile) {
        Copy-Item $defaultApiUrlFile -Destination (Join-Path $installerInput "api-base-url.txt") -Force
        Write-Host "Menggunakan default API URL dari api-base-url.txt"
    } else {
        Write-Host "api-base-url.txt tidak ditemukan, app akan fallback ke env/config user/localhost."
    }

    $resolvedIconPath = $null
    if ([string]::IsNullOrWhiteSpace($IconPath)) {
        $defaultIco = Join-Path $projectRoot "src\app-logo.ico"
        if (Test-Path $defaultIco) {
            $resolvedIconPath = (Resolve-Path $defaultIco).Path
        } else {
            $defaultPng = Join-Path $projectRoot "src\Logo Self Storage App.png"
            if (Test-Path $defaultPng) {
                $generatedIco = Join-Path $installerInput "app-logo.ico"
                Convert-PngToIco -PngPath $defaultPng -IcoPath $generatedIco
                $resolvedIconPath = $generatedIco
                Write-Host "Icon installer dibuat otomatis dari Logo Self Storage App.png"
            }
        }
    } else {
        $explicitIcon = Resolve-Path $IconPath -ErrorAction SilentlyContinue
        if ($explicitIcon) {
            $resolvedIconPath = $explicitIcon.Path
        } else {
            Write-Warning "Icon tidak ditemukan: $IconPath. Installer lanjut tanpa icon custom."
        }
    }

    Write-Host "[3/4] Build installer .exe dengan jpackage..."
    if (-not (Test-Path $outputDir)) {
        New-Item -ItemType Directory -Path $outputDir | Out-Null
    }

    $jpackageArgs = @(
        "--type", "exe",
        "--name", $AppName,
        "--vendor", $Vendor,
        "--description", "Self Storage Desktop Application",
        "--app-version", $AppVersion,
        "--input", $installerInput,
        "--main-jar", $jar.Name,
        "--main-class", "AppLauncher",
        "--dest", $outputDir,
        "--install-dir", $AppName,
        "--win-menu-group", $Vendor,
        "--win-dir-chooser",
        "--win-shortcut",
        "--win-shortcut-prompt",
        "--win-menu"
    )

    if (-not [string]::IsNullOrWhiteSpace($resolvedIconPath)) {
        $jpackageArgs += @("--icon", $resolvedIconPath)
        Write-Host "Menggunakan icon installer: $resolvedIconPath"
    }

    & jpackage @jpackageArgs

    Write-Host "[4/4] Selesai. Installer ada di: $outputDir"
}
finally {
    Pop-Location
}
