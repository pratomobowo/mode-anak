@echo off
REM Pasang Mode Anak ke tablet lewat kabel USB (Windows).
REM Taruh file ini, APK, dan isi folder platform-tools (adb.exe) di folder yang sama, lalu klik dua kali.
setlocal
set APK=%~dp0ModeAnak-0.6.0.apk
if not "%~1"=="" set APK=%~1
where adb >nul 2>nul
if errorlevel 1 (
  if exist "%~dp0adb.exe" (
    set ADB="%~dp0adb.exe"
  ) else (
    echo adb belum ada. Unduh "SDK Platform-Tools" dari developer.android.com/tools/releases/platform-tools
    echo lalu salin adb.exe, AdbWinApi.dll, AdbWinUsbApi.dll ke folder ini.
    pause
    exit /b 1
  )
) else (
  set ADB=adb
)
echo Menunggu tablet... (izinkan "Debugging USB" di layar tablet kalau diminta)
%ADB% wait-for-device
%ADB% install -r "%APK%"
REM Opsional: biar Penjaga Akses menyala/mati otomatis (aplikasi bank tetap jalan di luar sesi).
%ADB% shell pm grant id.modeanak android.permission.WRITE_SECURE_SETTINGS
if errorlevel 1 (
  echo Penjaga Akses belum bisa otomatis. Xiaomi: nyalakan "Debugging USB (Setelan keamanan)" di Opsi pengembang, lalu jalankan lagi.
) else (
  echo Penjaga Akses: menyala otomatis saat sesi dimulai.
)
echo.
echo Selesai! Buka aplikasi "Mode Anak" di tablet, buat PIN, lalu ikuti daftar Persiapan.
pause
