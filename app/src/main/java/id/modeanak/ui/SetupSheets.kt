package id.modeanak.ui

import android.content.Context
import android.os.Build

/** Info perangkat untuk menyesuaikan panduan (Xiaomi/HyperOS vs Android lain). */
object DeviceInfo {
    val isXiaomi: Boolean
        get() = listOf(Build.MANUFACTURER, Build.BRAND).any {
            it.orEmpty().lowercase() in setOf("xiaomi", "redmi", "poco")
        }

    /** Android 13+ mengunci Aksesibilitas untuk APK yang dipasang dari file ("Setelan terbatas"). */
    val hasRestrictedSettings: Boolean get() = Build.VERSION.SDK_INT >= 33
}

/** Langkah 1: kenapa harus lewat Pengaturan, dan apa yang dicari di sana. */
fun Context.guardSetupSheet(
    xiaomi: Boolean,
    restricted: Boolean,
    onOpenAccessibility: () -> Unit,
): Sheet {
    val steps = mutableListOf(
        "Ketuk \"Buka Aksesibilitas\", lalu cari bagian \"Aplikasi terunduh\" (Downloaded apps).",
        "Pilih \"Mode Anak – Penjaga Akses\", nyalakan, lalu Izinkan." +
            if (xiaomi) " HyperOS meminta menunggu hitung mundur dulu." else "",
    )
    if (restricted) {
        steps += "Tulisannya abu-abu (Restricted setting)? Itu normal untuk APK dari file. " +
            "Ketuk sekali, lalu kembali ke Mode Anak: kami pandu membuka kuncinya."
    }
    return Sheet(this)
        .icon(Glyph.Kind.SHIELD)
        .eyebrow("Langkah wajib")
        .title("Aktifkan Penjaga Akses.")
        .message("Demi keamanan, Android hanya mengizinkan pemilik HP menyalakan izin ini sendiri dari Pengaturan. Cukup sekali.")
        .content(numberedSteps(steps))
        .action("Buka Aksesibilitas") { onOpenAccessibility() }
        .action("Nanti", Btn.TEXT)
}

/** Langkah 2 (Android 13+): membuka "Setelan terbatas" lalu kembali menyalakan Penjaga Akses. */
fun Context.restrictedSettingSheet(
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
): Sheet = Sheet(this)
    .icon(Glyph.Kind.LOCK, Palette.CORAL_SOFT, Palette.CORAL)
    .eyebrow("Setelan terbatas")
    .title("Buka kuncinya dulu, sekali saja.")
    .content(
        numberedSteps(
            listOf(
                "Ketuk \"Buka Info aplikasi\".",
                "Ketuk menu ⋮ di kanan atas → \"Izinkan setelan terbatas\" (Allow restricted settings), lalu konfirmasi dengan PIN atau sidik jari HP.",
                "Kembali ke sini, ketuk \"Buka Aksesibilitas\", lalu nyalakan Penjaga Akses.",
            ),
        ),
    )
    .note("Menu ⋮ belum ada? Buka Aksesibilitas dan ketuk dulu Mode Anak yang abu-abu sekali, baru menunya muncul.")
    .action("Buka Info aplikasi", dismiss = false) { onOpenAppInfo() }
    .action("Buka Aksesibilitas", Btn.OUTLINE) { onOpenAccessibility() }
    .action("Nanti", Btn.TEXT)
