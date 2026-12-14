package id.modeanak.guard

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Menyalakan/mematikan Penjaga Akses tanpa membuka Pengaturan.
 *
 * Banyak aplikasi bank menolak jalan kalau ada layanan Aksesibilitas aktif, jadi penjaga hanya
 * dinyalakan selama sesi. Mematikan selalu bisa (penjaga mematikan dirinya sendiri). Menyalakan
 * otomatis butuh izin WRITE_SECURE_SETTINGS yang diberikan sekali lewat adb ([ADB_GRANT]);
 * tanpa izin itu, orang tua menyalakannya di Aksesibilitas saat memulai sesi.
 */
object GuardSwitch {
    const val ADB_GRANT = "adb shell pm grant id.modeanak android.permission.WRITE_SECURE_SETTINGS"

    fun canSwitch(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** true kalau penjaga berhasil dinyalakan tanpa campur tangan orang tua. */
    fun enable(ctx: Context): Boolean = write(ctx, true)

    private fun write(ctx: Context, on: Boolean): Boolean {
        if (!canSwitch(ctx)) return false
        return try {
            val cr = ctx.contentResolver
            val me = ComponentName(ctx, GuardService::class.java).flattenToString()
            val current = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, mergeServices(current, me, on))
            if (on) Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Daftar layanan aksesibilitas ("pkg/kelas:pkg/kelas") dengan [me] ditambah atau dibuang.
     * Layanan lain (mis. TalkBack) tidak diubah. Bentuk pendek "pkg/.Kelas" dianggap sama.
     */
    fun mergeServices(current: String?, me: String, on: Boolean): String {
        val mine = normalize(me)
        val others = current.orEmpty().split(':').map { it.trim() }.filter { it.isNotEmpty() && normalize(it) != mine }
        return (if (on) others + me else others).joinToString(":")
    }

    private fun normalize(flat: String): String {
        val slash = flat.indexOf('/')
        if (slash <= 0) return flat
        val pkg = flat.substring(0, slash)
        val cls = flat.substring(slash + 1)
        return "$pkg/" + if (cls.startsWith(".")) pkg + cls else cls
    }
}
