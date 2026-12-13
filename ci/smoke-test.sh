#!/usr/bin/env bash
# Uji asap di emulator: pasang APK debug, isi sesi 2 menit lewat shared_prefs, lalu cek perilaku penjaga.
# Hasil (screenshot, logcat, ringkasan) disimpan di folder output.
set -uo pipefail
APK="$1"
OUT="${2:-ci-output}"
PKG=id.modeanak
mkdir -p "$OUT"
FAIL=0
note() { echo "$*" | tee -a "$OUT/ringkasan.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

adb wait-for-device
adb install -r "$APK" || { note "GAGAL: install"; exit 1; }
adb logcat -c

# Izin yang di tablet asli diberikan orang tua lewat layar persiapan
adb shell appops set $PKG ACTIVATE_VPN allow
adb shell cmd notification allow_dnd $PKG
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true

NOW_MS=$(( $(adb shell date +%s | tr -d '\r') * 1000 ))
END_MS=$(( NOW_MS + 120000 ))
adb shell am force-stop $PKG

cat > /tmp/settings.xml <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <set name="allowed">
        <string>com.android.contacts</string>
        <string>com.android.camera2</string>
    </set>
    <boolean name="adFilter" value="true" />
    <boolean name="useDnd" value="true" />
    <string name="dnsProvider">adguard_family</string>
</map>
XML
cat > /tmp/session.xml <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="active" value="true" />
    <long name="startedAt" value="$NOW_MS" />
    <long name="endsAt" value="$END_MS" />
    <int name="planned" value="2" />
    <boolean name="warned5" value="true" />
</map>
XML
adb shell "run-as $PKG mkdir -p shared_prefs"
adb shell "run-as $PKG sh -c 'cat > shared_prefs/settings.xml'" < /tmp/settings.xml
adb shell "run-as $PKG sh -c 'cat > shared_prefs/session.xml'" < /tmp/session.xml

# Mulai sesi seperti orang tua menekan "Mulai": DND + VPN dinyalakan oleh penjaga
adb shell settings put secure enabled_accessibility_services $PKG/$PKG.guard.GuardService
adb shell settings put secure accessibility_enabled 1
sleep 4
adb shell am start -W -n $PKG/.ui.MainActivity
sleep 4
shot 1-beranda-anak

if adb shell dumpsys accessibility | grep -q "$PKG/.guard.GuardService\|$PKG/$PKG.guard.GuardService"; then
  note "OK: Penjaga Akses aktif"
else
  note "GAGAL: Penjaga Akses tidak aktif"; FAIL=1
fi

# Buka Pengaturan (tidak diizinkan) -> harus muncul layar blokir
adb shell am start -a android.settings.SETTINGS
sleep 4
shot 2-pengaturan-diblokir
if adb shell dumpsys window windows | grep -i "accessibility" | grep -qi "$PKG\|ACCESSIBILITY_OVERLAY"; then
  note "OK: ada jendela overlay Mode Anak saat Pengaturan dibuka"
else
  note "CEK MANUAL: overlay blokir tidak terdeteksi di dumpsys (lihat screenshot 2)"
fi

# Tombol Home -> harus kembali ke beranda anak
adb shell input keyevent KEYCODE_HOME
sleep 4
shot 3-setelah-home
TOP=$(adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" || true)
echo "$TOP" >> "$OUT/ringkasan.txt"
if echo "$TOP" | grep -q "KidHomeActivity"; then note "OK: Home kembali ke beranda anak"; else note "GAGAL: Home tidak kembali ke beranda anak"; FAIL=1; fi

# Aplikasi yang diizinkan boleh dibuka
adb shell monkey -p com.android.contacts -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 4
shot 4-kontak-diizinkan

# VPN filter iklan
if adb shell ip addr | grep -q "10.111.222.2"; then note "OK: VPN filter iklan aktif (10.111.222.2)"; else note "CEK: VPN filter iklan belum terlihat"; fi
ZEN=$(adb shell settings get global zen_mode | tr -d '\r')
note "Info: zen_mode=$ZEN (1 = Jangan Ganggu prioritas)"

# Tunggu waktu habis
NOW2=$(( $(adb shell date +%s | tr -d '\r') * 1000 ))
WAIT=$(( (END_MS - NOW2) / 1000 + 6 ))
[ $WAIT -gt 0 ] && sleep $WAIT
shot 5-waktu-habis
if adb shell "run-as $PKG cat shared_prefs/session.xml" | grep -q 'name="timeUp" value="true"'; then
  note "OK: sesi ditandai waktu habis"
else
  note "GAGAL: sesi tidak ditandai waktu habis"; FAIL=1
fi

adb logcat -d > "$OUT/logcat.txt"
if grep -A20 "FATAL EXCEPTION" "$OUT/logcat.txt" | grep -q "$PKG"; then
  note "GAGAL: aplikasi crash (lihat logcat.txt)"; FAIL=1
else
  note "OK: tidak ada crash"
fi
exit $FAIL
