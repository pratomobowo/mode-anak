package id.modeanak.guard

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/** Admin perangkat hanya untuk mencegah uninstall tanpa izin. Tidak memakai kebijakan apa pun. */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        "Kalau dinonaktifkan, Mode Anak bisa dihapus tanpa PIN orang tua."
}
