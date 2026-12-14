# Mode Anak (MVP 0.6.0)

Aplikasi Android untuk meminjamkan tablet/HP orang tua ke anak dengan aman. Dibuat untuk pemakaian keluarga, diuji untuk Xiaomi Pad 7 (HyperOS 3) dan HP Android lain seperti Pixel (Android 13–16).

Selama **sesi anak** berjalan:

- **Pasang aplikasi wajib PIN.** Dua mode akses aplikasi:
  - **Semua aplikasi** (default): anak bebas membuka aplikasi apa pun, kecuali toko aplikasi (Play Store, GetApps, dll.), pemasang APK, Pengaturan, serta aplikasi bank, dompet digital, dan belanja (dikenali otomatis dari daftar + nama aplikasinya). Orang tua bisa mengunci aplikasi tertentu (mis. WhatsApp, Galeri) atau membuka kunci aplikasi yang ternyata aman.
  - **Hanya yang dipilih**: paling ketat, hanya aplikasi yang dicentang orang tua.

  Yang terkunci ditutup layar "Akses dibatasi". Orang tua bisa mengizinkan sementara dengan PIN.
- **Waktu dibatasi** sesuai durasi yang diatur orang tua. Peringatan muncul 5 menit dan 1 menit sebelum habis. Saat habis, layar terkunci sampai orang tua memasukkan PIN, lalu bisa memilih +15 menit, +30 menit, atau mengakhiri sesi.
- **Iklan di game ditahan**:
  - Iklan yang membuka Play Store atau browser akan tertahan layar blokir.
  - Filter DNS (VPN lokal, otomatis, tanpa setel DNS manual) memblokir iklan, situs dewasa, dan malware. Pilihan default adalah AdGuard Keluarga, yang juga menyalakan SafeSearch dan Mode Terbatas YouTube.
- **YouTube Shorts diblokir**: kalau Shorts terbuka, aplikasi otomatis kembali ke layar sebelumnya.
- **Jangan Ganggu**: chat dan notifikasi orang tua tidak muncul di layar anak. Suara game, video, dan alarm tetap jalan.
- **Layar anak** berisi aplikasi yang boleh dibuka, lengkap dengan kolom cari aplikasi dan sisa waktu.
- **Riwayat sesi**: lama main, aplikasi yang dibuka, dan jumlah akses yang diblokir.

Di luar sesi, tablet berjalan normal seperti biasa.

Semua data (PIN yang di-hash, daftar aplikasi, riwayat) hanya disimpan di tablet. Tidak ada server dan tidak ada akun.

## Isi folder

| Path | Isi |
|---|---|
| `dist/ModeAnak-0.6.0.apk` | APK siap pasang |
| `dist/preview/` | Cuplikan tampilan |
| `dist/install.sh`, `dist/install.bat` | Skrip pasang lewat kabel USB (ADB) |
| `app/` | Kode sumber (Kotlin, tanpa library tambahan; font Plus Jakarta Sans, lisensi OFL di `licenses/`) |
| `.github/workflows/build.yml` | Build otomatis dan uji emulator di GitHub Actions |
| `keystore/`, `keystore.properties` | **Kunci tanda tangan: rahasia, jangan dipublikasikan** (sudah masuk `.gitignore`) |

## Cara pasang di Xiaomi Pad 7

### Cara A: lewat laptop dan kabel USB (disarankan)

Cara ini mencegah Android memberi label "setelan dibatasi", jadi Penjaga Akses bisa langsung diaktifkan.

1. Di tablet, buka **Setelan → Tentang tablet**, lalu ketuk **Versi OS** 7 kali sampai muncul "Anda sekarang developer".
2. Buka **Setelan → Setelan tambahan → Opsi pengembang**. Aktifkan **Debugging USB**. Kalau ada, aktifkan juga **Instal via USB**.
3. Di laptop, unduh **SDK Platform-Tools** dari developer.android.com.
4. Sambungkan tablet ke laptop, lalu jalankan `dist/install.sh` (macOS/Linux) atau `dist/install.bat` (Windows). Skrip ini juga memberi izin supaya **Penjaga Akses menyala otomatis** saat sesi dimulai. Bisa juga manual:
   ```
   adb install -r ModeAnak-0.6.0.apk
   adb shell pm grant id.modeanak android.permission.WRITE_SECURE_SETTINGS
   ```
   Di Xiaomi, perintah kedua butuh **Debugging USB (Setelan keamanan)** aktif di Opsi pengembang.
5. Setelah terpasang, **Debugging USB boleh dimatikan lagi**. Izinnya tetap tersimpan sampai Mode Anak dihapus.

### Cara B: salin APK ke tablet lalu pasang langsung

1. Pasang APK seperti biasa. HyperOS akan meminta izin "pasang dari sumber ini".
2. Android 13+ mengunci Aksesibilitas untuk APK yang dipasang dari file (tulisan abu-abu "Restricted setting / Setelan terbatas"). Mode Anak memandu langkahnya: ketuk dulu item yang abu-abu sekali, lalu **Info aplikasi Mode Anak → menu ⋮ → Izinkan setelan terbatas**, lalu nyalakan lagi. Pasang lewat kabel (Cara A) tidak kena kunci ini.

## Setelah terpasang

1. Buka **Mode Anak**, lalu buat **PIN orang tua** (4–6 angka). Jangan beri tahu anak. Posisi angka di papan PIN diacak setiap kali tampil, supaya anak tidak bisa menghafal gerakan jari orang tua.
2. Ikuti daftar **Persiapan** di beranda:
   - **Penjaga Akses** (wajib, sekali di awal): Aksesibilitas → Aplikasi terunduh → "Mode Anak – Penjaga Akses" → aktifkan.
   - **Aplikasi untuk anak** (opsional di mode Semua aplikasi): kunci aplikasi yang tidak boleh dibuka, atau ganti ke mode **Hanya yang dipilih**.
   - **Filter iklan**: izinkan VPN lokal. Selama sesi akan muncul ikon kunci 🔑, itu normal.
   - **Akses Jangan Ganggu**.
   - **Notifikasi** sisa waktu.
   - **Cegah uninstall** (admin perangkat).
   - **Izin khusus HyperOS** (hanya muncul di HP/tablet Xiaomi):
     - Autostart: aktif.
     - Penghemat baterai: "Tanpa batasan".
     - Izin lainnya: "Tampilkan jendela pop-up saat berjalan di latar belakang".
     - Kunci kartu Mode Anak di layar Terbaru.
3. Tambahan di Play Store: **Setelan → Autentikasi → Wajibkan autentikasi untuk pembelian**.

## Cara pakai

1. Buka Mode Anak, pilih durasi (− / +, tombol cepat, atau ketuk angka/ikon pensil untuk **mengetik sendiri**, mis. 1-3-0 = 1 jam 30 menit; maksimal 6 jam), lalu tekan **Mulai sesi**.
2. Anak hanya melihat **beranda anak** berisi aplikasi yang boleh dibuka dan sisa waktu. Tombol Home dan Terbaru selalu kembali ke beranda anak.
3. Untuk menambah waktu (+15, +30, atau ketik sendiri) atau mengakhiri sesi lebih awal: **tekan lama** tombol "🔒 Orang tua", lalu masukkan PIN.
4. Saat waktu habis, video dan game dihentikan, lalu layar "Waktu main sudah habis" muncul sampai orang tua memasukkan PIN.

## Hal yang perlu diketahui (MVP)

- **Belum diuji di Pad 7 asli.** Pengujian sejauh ini:
  - Unit test (paket DNS, aturan akses, PIN, waktu).
  - Lint Android.
  - Uji otomatis di emulator Android 15 lewat GitHub Actions (bukan HyperOS).
- **Kalau ada yang aneh**, catat langkah dan screenshot-nya untuk perbaikan. Yang paling mungkin berbeda di HyperOS:
  - nama paket launcher,
  - Game Turbo,
  - kebijakan baterai.
- **Celah yang masih ada**:
  - Anak yang sangat paham bisa me-restart ke **Safe Mode**, karena aplikasi pihak ketiga mati di mode itu. Untuk usia 5–8 tahun ini jarang.
  - Perlindungan penuh hanya bisa lewat Device Owner atau Family Link di perangkat anak sendiri.
- **Private DNS**: kalau diatur ke nama host tertentu (Setelan → Koneksi → DNS pribadi), filter VPN bisa terlewati. Biarkan di **Otomatis** atau **Mati**.
- **Aplikasi bank** (BCA mobile, dll.) menolak jalan kalau ada layanan Aksesibilitas aktif. Karena itu Penjaga Akses **hanya menyala selama sesi** dan mematikan dirinya sendiri setelah sesi selesai (bisa diubah di Pengaturan → Penjaga Akses).
  - Dengan izin dari `adb shell pm grant ...` (lihat Cara A), penjaga menyala lagi otomatis saat sesi dimulai.
  - Tanpa izin itu, Mode Anak meminta orang tua menyalakannya di Aksesibilitas setiap kali memulai sesi.
- **VPN lain** (misalnya VPN kantor) akan tergantikan selama sesi anak berjalan.
- **Deteksi Shorts** bergantung pada ID tampilan di aplikasi YouTube. Kalau YouTube mengubah tampilannya, deteksi perlu diperbarui. Untuk anak 5–8 tahun, **YouTube Kids** lebih aman.

## Build sendiri

Kebutuhan: JDK 17+ dan Android SDK (platform 36).

```bash
./gradlew testDebugUnitTest assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Tanpa `keystore.properties`, APK rilis ditandatangani kunci debug.

Render ulang cuplikan tampilan (tanpa emulator, hasil di `app/src/test/snapshots/images/`):

```bash
./gradlew recordPaparazziDebug -Pmodeanak.compileSdk=34 --tests '*PreviewTest*'
```

### GitHub Actions

Workflow `.github/workflows/build.yml` menjalankan unit test, lint, build APK, lalu **uji di emulator Android**: blokir Pengaturan, tombol Home, waktu habis, VPN, dan crash. Hasilnya, termasuk screenshot, diunggah sebagai artifact.

Supaya APK dari GitHub bisa **meng-update** APK yang sudah terpasang di tablet, tambahkan dua secret di repo (**Settings → Secrets and variables → Actions**):

- `KEYSTORE_BASE64`: isi `base64 -w0 keystore/mode-anak-release.jks`
- `KEYSTORE_PASSWORD`: nilai `storePassword` di `keystore.properties`

**Simpan file keystore baik-baik.** Update aplikasi harus ditandatangani kunci yang sama. Kalau kunci hilang, Mode Anak harus di-uninstall dulu, dan PIN serta pengaturannya ikut hilang. **Jangan pernah commit keystore ke repo.**

## Atribusi

- Deteksi YouTube Shorts diadaptasi dari [Shorts Blocker](https://github.com/atick-faisal/Shorts-Blocker) oleh atick-faisal (Lisensi Apache 2.0).
- Font [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans) oleh Tokotype (SIL Open Font License 1.1).
- Filter DNS memakai layanan publik [AdGuard DNS](https://adguard-dns.io/) dan Cloudflare for Families.
- Pendekatan VPN-lokal-khusus-DNS mengikuti pola yang dipakai aplikasi open-source seperti DNS66/Daedalus.
