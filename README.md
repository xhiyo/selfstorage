# Self Storage - Deployment Runbook

Dokumen ini untuk setup full sampai aplikasi bisa dipakai user lain.

## A. Siapkan Server Backend (sekali)

1. Buka PowerShell as Administrator.
2. Pastikan Java 17 terpasang.
3. Simpan file service-account Firebase JSON di lokasi aman, contoh:
   C:\secure\selfstorage-admin.json
4. Build backend:

Set-Location C:\Users\Fabian\Downloads\SelfProjectExercise\backend
..\tools\apache-maven-3.9.9\bin\mvn.cmd -q package -DskipTests

5. Buka firewall untuk port backend (default 8080):

.\open-backend-firewall.ps1 -Port 8080

6. Install backend sebagai Windows Service (auto start saat boot):

.\install-backend-service.ps1 -CredentialPath "C:\secure\selfstorage-admin.json" -Port 8080

7. Verifikasi backend:

Invoke-WebRequest -UseBasicParsing http://localhost:8080/health

Jika normal, response body: {"status":"ok"}

## B. Set Default URL untuk Installer Desktop

Agar user tidak perlu set env var manual:

Set-Location C:\Users\Fabian\Downloads\SelfProjectExercise\main
.\set-installer-api-url.ps1 -ApiBaseUrl "http://IP_SERVER_KAMU:8080"

Script di atas membuat file api-base-url.txt yang otomatis dibundel saat build installer.

## C. Build Installer Desktop

Masih di folder main:

.\build-installer.ps1 -AppName "SelfStorage" -AppVersion "1.0.0"

Output .exe ada di folder dist_release.

## D. Distribusi ke Teman

1. Kirim file .exe dari dist_release ke teman.
2. Teman install dan langsung pakai.

Jika butuh override URL backend di PC teman:

.\set-api-url.ps1 -ApiBaseUrl "http://IP_SERVER_KAMU:8080"

## E. Operasional Harian Server

Cek status service:

Get-Service -Name SelfStorageBackend

Restart service:

Restart-Service -Name SelfStorageBackend

Hapus service (jika perlu rollback):

.\remove-backend-service.ps1 -ServiceName "SelfStorageBackend"

## F. Catatan Penting

- Jangan pernah kirim service-account JSON ke user/client.
- Simpan credential hanya di server backend.
- Untuk akses internet publik, sangat disarankan pakai HTTPS lewat reverse proxy.
