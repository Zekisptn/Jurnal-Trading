<#
.SYNOPSIS
    Build, pasang, dan jalankan aplikasi Jurnal Trading di emulator.

.EXAMPLE
    .\run.ps1                  # pakai emulator yang sudah jalan, atau Medium_Phone jika belum ada
    .\run.ps1 -Avd Pixel_5     # pilih AVD lain bila emulator perlu dijalankan
#>
param(
    [string]$Avd = "Medium_Phone"
)

# Native command (adb, gradlew) menulis ke stderr secara normal, jadi jangan hentikan skrip
# karena itu. Keberhasilan dicek lewat $LASTEXITCODE.
$ErrorActionPreference = "Continue"
Set-Location $PSScriptRoot

$PackageName = "com.example.jurnaltreding"
$MainActivity = "$PackageName/.MainActivity"

# --- JAVA_HOME: pakai JDK bawaan Android Studio jika belum diatur ---
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $jbr = "C:\Program Files\Android\Android Studio\jbr"
    if (-not (Test-Path "$jbr\bin\java.exe")) {
        Write-Host "JDK tidak ditemukan. Atur JAVA_HOME atau pasang Android Studio." -ForegroundColor Red
        exit 1
    }
    $env:JAVA_HOME = $jbr
}

# --- Lokasi Android SDK ---
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$adb = Join-Path $sdk "platform-tools\adb.exe"
$emulator = Join-Path $sdk "emulator\emulator.exe"
if (-not (Test-Path $adb)) {
    Write-Host "adb tidak ditemukan di $adb" -ForegroundColor Red
    exit 1
}

# Jendela emulator sering lebih tinggi dari layar laptop (layar 1080x2400) atau terbuka di luar
# batas atas layar, sehingga hanya setengahnya terlihat. Fungsi ini memindahkan dan
# mengecilkan jendelanya agar muat. Tidak melakukan apa-apa jika emulator tidak punya jendela
# sendiri (mis. dijalankan dari dalam Android Studio).
Add-Type -AssemblyName System.Windows.Forms
Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;
public class EmuWin {
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out RECT r);
    [DllImport("user32.dll")] public static extern bool SetWindowPos(IntPtr h, IntPtr after, int x, int y, int w, int hgt, uint flags);
    public struct RECT { public int Left, Top, Right, Bottom; }
}
"@
function Fit-EmulatorWindow {
    $proc = $null
    for ($i = 0; $i -lt 15 -and -not $proc; $i++) {
        $proc = Get-Process -Name "qemu-system-x86_64" -ErrorAction SilentlyContinue |
            Where-Object { $_.MainWindowHandle -ne 0 } | Select-Object -First 1
        if (-not $proc) { Start-Sleep -Seconds 2 }
    }
    if (-not $proc) { return }
    $area = [System.Windows.Forms.Screen]::PrimaryScreen.WorkingArea
    $rect = New-Object EmuWin+RECT
    [EmuWin]::GetWindowRect($proc.MainWindowHandle, [ref]$rect) | Out-Null
    $w = $rect.Right - $rect.Left
    $h = $rect.Bottom - $rect.Top
    $maxH = $area.Height - 60
    if ($h -gt $maxH) {
        $w = [int]($w * $maxH / $h)
        $h = $maxH
    }
    $x = $area.Left + [int](($area.Width - $w) / 2)
    # 0x44 = SWP_NOZORDER | SWP_SHOWWINDOW
    [EmuWin]::SetWindowPos($proc.MainWindowHandle, [IntPtr]::Zero, $x, $area.Top, $w, $h, 0x44) | Out-Null
}

function Get-ReadyDevices {
    & $adb devices | Select-String "\sdevice$" | ForEach-Object { ($_ -split "\s+")[0] }
}

# --- Pastikan ada emulator/perangkat yang siap ---
$devices = @(Get-ReadyDevices)
if ($devices.Count -eq 0) {
    if (-not (Test-Path $emulator)) {
        Write-Host "Tidak ada perangkat dan emulator.exe tidak ditemukan." -ForegroundColor Red
        exit 1
    }
    Write-Host "Menjalankan emulator $Avd ..." -ForegroundColor Cyan
    # DNS bawaan emulator sering gagal (adapter WSL/VPN di komputer host), padahal fitur harga
    # saham butuh internet. Pakai DNS yang dipakai komputer ini; jaringan kampus/kantor sering
    # memblokir DNS publik seperti 8.8.8.8, jadi itu hanya cadangan.
    $dnsList = @(
        Get-NetIPConfiguration -ErrorAction SilentlyContinue |
            Where-Object { $_.IPv4DefaultGateway -and $_.NetAdapter.Status -eq "Up" } |
            ForEach-Object { $_.DNSServer.ServerAddresses } |
            Where-Object { $_ -match '^\d{1,3}(\.\d{1,3}){3}$' } |
            Select-Object -Unique -First 4
    )
    $dns = if ($dnsList.Count -gt 0) { $dnsList -join "," } else { "8.8.8.8,1.1.1.1" }
    Write-Host "DNS emulator: $dns" -ForegroundColor DarkGray
    # -no-snapshot-load/-save: selalu boot dingin dan jangan menyimpan snapshot. Snapshot yang
    # tersimpan saat emulator sedang macet (layar hitam, tanpa fokus jendela) akan dimuat lagi
    # dan menghidupkan kembali keadaan rusak yang sama.
    # -gpu swiftshader_indirect: render lewat software. Mode GPU "auto" di laptop ini beberapa kali
    # menghasilkan layar hitam walau aplikasi berjalan; render software lebih lambat tetapi stabil.
    Start-Process -FilePath $emulator -ArgumentList "-avd", $Avd, "-dns-server", $dns, "-no-snapshot-load", "-no-snapshot-save", "-gpu", "swiftshader_indirect"
    & $adb wait-for-device

    $booted = $false
    for ($i = 0; $i -lt 90; $i++) {
        $flag = (& $adb shell getprop sys.boot_completed 2>$null | Out-String).Trim()
        if ($flag -eq "1") { $booted = $true; break }
        Start-Sleep -Seconds 4
    }
    if (-not $booted) {
        Write-Host "Emulator tidak selesai boot. Coba jalankan ulang." -ForegroundColor Red
        exit 1
    }
    Start-Sleep -Seconds 5   # beri waktu package manager siap
}

Fit-EmulatorWindow

# --- Build dan pasang ---
Write-Host "Membangun dan memasang aplikasi ..." -ForegroundColor Cyan
& .\gradlew.bat installDebug
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build atau instalasi gagal (kode $LASTEXITCODE)." -ForegroundColor Red
    exit $LASTEXITCODE
}

# --- Buka aplikasi ---
Write-Host "Membuka aplikasi ..." -ForegroundColor Cyan
& $adb shell am force-stop $PackageName
& $adb shell am start -n $MainActivity
if ($LASTEXITCODE -ne 0) {
    Write-Host "Gagal membuka aplikasi." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host "Selesai. Akun demo: demo@jurnaltrading.id / demo1234" -ForegroundColor Green
