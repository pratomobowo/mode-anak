#!/usr/bin/env bash
# Pasang Mode Anak ke tablet lewat kabel USB (macOS/Linux).
# Lewat ADB, Android tidak memberi label "setelan dibatasi", jadi Penjaga Akses bisa langsung diaktifkan.
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
APK="${1:-$DIR/ModeAnak-0.6.0.apk}"
if ! command -v adb >/dev/null 2>&1; then
  echo "adb belum ada. Unduh 'SDK Platform-Tools' dari developer.android.com/tools/releases/platform-tools"
  echo "lalu jalankan skrip ini lagi dari folder yang sama, atau tambahkan folder platform-tools ke PATH."
  exit 1
fi
echo "Menunggu tablet... (izinkan 'Debugging USB' di layar tablet kalau diminta)"
adb wait-for-device
adb install -r "$APK"
# Opsional: biar Penjaga Akses menyala/mati otomatis (aplikasi bank tetap jalan di luar sesi).
if adb shell pm grant id.modeanak android.permission.WRITE_SECURE_SETTINGS; then
  echo "Penjaga Akses: menyala otomatis saat sesi dimulai."
else
  echo "Penjaga Akses belum bisa otomatis. Xiaomi: nyalakan 'Debugging USB (Setelan keamanan)' di Opsi pengembang, lalu jalankan skrip ini lagi."
fi
echo
echo "Selesai! Buka aplikasi 'Mode Anak' di tablet, buat PIN, lalu ikuti daftar Persiapan."
