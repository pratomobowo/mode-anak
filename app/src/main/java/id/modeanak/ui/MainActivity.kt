package id.modeanak.ui

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import id.modeanak.core.AppCatalog
import id.modeanak.core.DndController
import id.modeanak.core.Prefs
import id.modeanak.core.SessionController
import id.modeanak.core.SessionStore
import id.modeanak.core.TimeText
import id.modeanak.guard.AdminReceiver
import id.modeanak.guard.GuardService

/** Beranda orang tua: atur durasi, cek persiapan, mulai sesi. */
class MainActivity : Activity() {

    companion object {
        const val EXTRA_SESSION_ENDED = "session_ended"
        private const val REQ_VPN = 10
        private const val REQ_NOTIF = 11
        private const val MIN_MINUTES = 5
        private const val MAX_MINUTES = 240
    }

    private lateinit var prefs: Prefs
    private var minutes = 30
    private var startAfterVpn = false
    private var minutesView: TextView? = null
    private var createPinDialog: AlertDialog? = null

    private data class Step(
        val title: String,
        val desc: String,
        val done: Boolean,
        val required: Boolean,
        val action: String?,
        val onAction: (() -> Unit)?,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        minutes = prefs.defaultMinutes
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        if (i?.getBooleanExtra(EXTRA_SESSION_ENDED, false) == true) {
            Toast.makeText(this, "Sesi anak selesai. Tablet kembali normal.", Toast.LENGTH_LONG).show()
            i.removeExtra(EXTRA_SESSION_ENDED)
        }
    }

    override fun onResume() {
        super.onResume()
        if (SessionStore(this).active) {
            startActivity(Intent(this, KidHomeActivity::class.java))
            finish()
            return
        }
        render()
        if (!prefs.hasPin && createPinDialog?.isShowing != true) {
            createPinDialog = PinGate.create(this, cancelable = false) { render() }
        }
    }

    private fun render() {
        val col = scrollPage()
        col.addView(header())
        col.addView(sessionCard())
        col.addView(checklistCard())
        col.addView(menuRow())
        col.addView(label("Semua data (PIN, daftar aplikasi, riwayat) hanya disimpan di tablet ini.", 13f, Palette.MUTED))
    }

    private fun header(): View {
        val box = vbox(4)
        box.addView(label("Mode Anak", 30f, Palette.TEXT, bold = true))
        box.addView(
            label(
                "Pinjamkan tablet ke anak dengan aman: hanya aplikasi pilihan, waktu terbatas, iklan nyasar ditahan, " +
                    "Play Store dan pengaturan terkunci PIN.",
                15f, Palette.MUTED,
            ),
        )
        return box
    }

    // ---------- Kartu durasi ----------

    private fun sessionCard(): View {
        val c = card(14)
        c.addView(label("Durasi main", 18f, bold = true))

        val stepper = hbox(16).apply { gravity = Gravity.CENTER }
        val mv = label(TimeText.minutesLabel(minutes), 28f, Palette.PRIMARY_DARK, bold = true).apply {
            gravity = Gravity.CENTER
            minWidth = dp(180)
        }
        minutesView = mv
        stepper.addView(button("−", BtnStyle.SECONDARY) { setMinutes(minutes - 5) }.apply { textSize = 24f }, wrap())
        stepper.addView(mv, wrap())
        stepper.addView(button("+", BtnStyle.SECONDARY) { setMinutes(minutes + 5) }.apply { textSize = 24f }, wrap())
        c.addView(stepper, matchWrap())

        val chips = hbox(8).apply { gravity = Gravity.CENTER }
        for (m in listOf(15, 30, 45, 60, 90)) {
            chips.addView(
                button(TimeText.minutesLabel(m), BtnStyle.GHOST) { setMinutes(m) }.apply {
                    textSize = 14f
                    setPadding(dp(12), dp(4), dp(12), dp(4))
                },
                wrap(),
            )
        }
        c.addView(chips, matchWrap())

        c.addView(button("▶  Mulai Mode Anak", BtnStyle.PRIMARY) { tryStart() }.apply { textSize = 18f }, matchWrap())
        c.addView(
            label(
                "Saat waktu habis, layar terkunci sampai orang tua memasukkan PIN. Peringatan muncul 5 dan 1 menit sebelumnya.",
                13f, Palette.MUTED,
            ),
        )
        return c
    }

    private fun setMinutes(m: Int) {
        minutes = m.coerceIn(MIN_MINUTES, MAX_MINUTES)
        minutesView?.text = TimeText.minutesLabel(minutes)
    }

    // ---------- Persiapan ----------

    private fun steps(): List<Step> {
        val allowedCount = prefs.allowedPackages.count { AppCatalog.isInstalled(this, it) }
        val list = mutableListOf<Step>()
        list += Step(
            "Penjaga Akses (Aksesibilitas)",
            "Wajib. Buka Aksesibilitas → Aplikasi terunduh → \"Mode Anak – Penjaga Akses\" → aktifkan. " +
                "Kalau tombolnya abu-abu/“setelan dibatasi”: buka Info aplikasi → menu ⋮ → Izinkan setelan terbatas, lalu coba lagi.",
            GuardService.isEnabled(this), true, "Atur",
        ) { openAccessibility() }
        list += Step(
            "Aplikasi untuk anak",
            if (allowedCount > 0) "$allowedCount aplikasi diizinkan." else "Wajib. Pilih game/aplikasi yang boleh dibuka anak.",
            allowedCount > 0, true, "Pilih",
        ) { PinGate.ask(this) { startActivity(Intent(this, AppPickerActivity::class.java)) } }
        if (prefs.adFilterEnabled) {
            list += Step(
                "Filter iklan (VPN lokal)",
                "Menahan iklan dan situs berbahaya di aplikasi anak. Muncul ikon kunci 🔑 selama sesi; itu normal.",
                vpnReady(), false, "Izinkan",
            ) { requestVpn(false) }
        }
        if (prefs.useDnd) {
            list += Step(
                "Akses Jangan Ganggu",
                "Supaya chat dan notifikasi orang tua tidak muncul di layar anak. Cari \"Mode Anak\" lalu izinkan.",
                DndController.hasAccess(this), false, "Atur",
            ) { safeStart(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list += Step(
                "Notifikasi sisa waktu",
                "Menampilkan sisa waktu di bilah notifikasi.",
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
                false, "Izinkan",
            ) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF) }
        }
        list += Step(
            "Cegah uninstall",
            "Mengaktifkan admin perangkat supaya Mode Anak tidak bisa dihapus diam-diam.",
            isAdminActive(), false, "Aktifkan",
        ) { requestAdmin() }
        list += Step(
            "Izin khusus HyperOS",
            "Autostart, baterai \"Tanpa batasan\", dan \"Tampilkan jendela pop-up saat berjalan di latar belakang\". " +
                "Tanpa ini, HyperOS bisa mematikan penjaga.",
            prefs.hyperosDone, false, "Atur",
        ) { showHyperOsSteps() }
        return list
    }

    private fun checklistCard(): View {
        val all = steps()
        val c = card(12)
        val ready = all.count { it.done }
        c.addView(label("Persiapan ($ready dari ${all.size} siap)", 18f, bold = true))
        for (s in all) c.addView(stepRow(s), matchWrap())
        c.addView(
            label(
                "Tips: di Play Store, aktifkan Setelan → Autentikasi → \"Wajibkan autentikasi untuk pembelian\" sebagai lapisan tambahan.",
                13f, Palette.MUTED,
            ),
        )
        return c
    }

    private fun stepRow(s: Step): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        val icon = when {
            s.done -> "✅"
            s.required -> "❗"
            else -> "⚠️"
        }
        row.addView(label(icon, 20f).apply { setPadding(0, 0, dp(12), 0) }, wrap())
        val texts = vbox(2)
        texts.addView(label(s.title, 16f, bold = true))
        texts.addView(label(s.desc, 13f, Palette.MUTED))
        row.addView(texts, weighted())
        if (!s.done && s.action != null && s.onAction != null) {
            val a = s.onAction
            row.addView(
                button(s.action, BtnStyle.SECONDARY) { a() }.apply { setPadding(dp(16), dp(6), dp(16), dp(6)) },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = dp(12)
                },
            )
        }
        return row
    }

    private fun menuRow(): View {
        val row = hbox(10)
        val n = prefs.allowedPackages.size
        row.addView(
            button("Aplikasi anak ($n)", BtnStyle.SECONDARY) {
                PinGate.ask(this) { startActivity(Intent(this, AppPickerActivity::class.java)) }
            },
            weighted(),
        )
        row.addView(
            button("Pengaturan", BtnStyle.SECONDARY) {
                PinGate.ask(this) { startActivity(Intent(this, SettingsActivity::class.java)) }
            },
            weighted(),
        )
        row.addView(button("Riwayat", BtnStyle.SECONDARY) { startActivity(Intent(this, HistoryActivity::class.java)) }, weighted())
        return row
    }

    // ---------- Mulai sesi ----------

    private fun tryStart() {
        val missing = steps().filter { it.required && !it.done }
        if (missing.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Belum bisa mulai")
                .setMessage("Selesaikan dulu:\n\n" + missing.joinToString("\n") { "• ${it.title}" })
                .setPositiveButton("Oke", null)
                .show()
            return
        }
        if (prefs.adFilterEnabled && !vpnReady()) {
            AlertDialog.Builder(this)
                .setTitle("Filter iklan belum diizinkan")
                .setMessage("Izinkan VPN lokal Mode Anak supaya iklan di game tidak membuka Play Store atau situs aneh.")
                .setPositiveButton("Izinkan") { _, _ -> requestVpn(true) }
                .setNegativeButton("Mulai tanpa filter") { _, _ -> startSession() }
                .show()
            return
        }
        startSession()
    }

    private fun startSession() {
        prefs.defaultMinutes = minutes
        SessionController.start(this, minutes)
        Toast.makeText(this, "Mode Anak dimulai: ${TimeText.minutesLabel(minutes)}", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, KidHomeActivity::class.java))
        finish()
    }

    // ---------- Izin ----------

    private fun vpnReady(): Boolean = try { VpnService.prepare(this) == null } catch (e: Exception) { false }

    private fun requestVpn(thenStart: Boolean) {
        val i = try { VpnService.prepare(this) } catch (e: Exception) { null }
        if (i == null) {
            if (thenStart) startSession() else render()
            return
        }
        startAfterVpn = thenStart
        try {
            startActivityForResult(i, REQ_VPN)
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak bisa membuka izin VPN", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Activity framework API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VPN) {
            if (resultCode == RESULT_OK && startAfterVpn) {
                startAfterVpn = false
                startSession()
                return
            }
            if (resultCode != RESULT_OK) {
                Toast.makeText(this, "Izin VPN ditolak. Cek juga: tidak ada VPN lain yang \"selalu aktif\".", Toast.LENGTH_LONG).show()
            }
            startAfterVpn = false
        }
    }

    private fun isAdminActive(): Boolean =
        getSystemService(DevicePolicyManager::class.java).isAdminActive(ComponentName(this, AdminReceiver::class.java))

    private fun requestAdmin() {
        val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(this, AdminReceiver::class.java))
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Mencegah Mode Anak dihapus tanpa PIN orang tua.")
        safeStart(i)
    }

    private fun openAccessibility() {
        AlertDialog.Builder(this)
            .setTitle("Aktifkan Penjaga Akses")
            .setMessage(
                "1. Di halaman berikut, pilih \"Aplikasi terunduh\" (atau langsung cari \"Mode Anak\").\n" +
                    "2. Ketuk \"Mode Anak – Penjaga Akses\" lalu aktifkan.\n" +
                    "3. HyperOS akan menampilkan peringatan dengan hitung mundur; tunggu lalu izinkan.\n\n" +
                    "Kalau tombolnya terkunci (\"setelan dibatasi\"), kembali ke sini dan ketuk \"Info aplikasi\": " +
                    "menu ⋮ di kanan atas → Izinkan setelan terbatas.",
            )
            .setPositiveButton("Buka Aksesibilitas") { _, _ -> safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            .setNeutralButton("Info aplikasi") { _, _ -> openAppDetails() }
            .setNegativeButton("Nanti", null)
            .show()
    }

    private fun showHyperOsSteps() {
        AlertDialog.Builder(this)
            .setTitle("Izin khusus HyperOS")
            .setMessage(
                "Supaya penjaga tidak dimatikan HyperOS:\n\n" +
                    "1. Autostart: aktifkan untuk Mode Anak.\n" +
                    "2. Info aplikasi → Penghemat baterai → \"Tanpa batasan\".\n" +
                    "3. Info aplikasi → Izin lainnya → \"Tampilkan jendela pop-up saat berjalan di latar belakang\" → Izinkan.\n" +
                    "4. Di layar Terbaru (recent apps), tahan kartu Mode Anak → ikon gembok, supaya tidak ikut dibersihkan.",
            )
            .setPositiveButton("Sudah saya atur") { _, _ ->
                prefs.hyperosDone = true
                render()
            }
            .setNeutralButton("Buka Autostart") { _, _ -> openAutostart() }
            .setNegativeButton("Info aplikasi") { _, _ -> openOtherPermissions() }
            .show()
    }

    private fun openAutostart() {
        val i = Intent().setComponent(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        )
        if (!safeStart(i, quiet = true)) openAppDetails()
    }

    private fun openOtherPermissions() {
        val i = Intent("miui.intent.action.APP_PERM_EDITOR")
            .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
            .putExtra("extra_pkgname", packageName)
        if (!safeStart(i, quiet = true)) openAppDetails()
    }

    private fun openAppDetails() {
        safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private fun safeStart(i: Intent, quiet: Boolean = false): Boolean = try {
        startActivity(i)
        true
    } catch (e: Exception) {
        if (!quiet) Toast.makeText(this, "Halaman pengaturan tidak ditemukan di perangkat ini", Toast.LENGTH_SHORT).show()
        false
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }
}
