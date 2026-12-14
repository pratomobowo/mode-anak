package id.modeanak.ui

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import id.modeanak.core.AppCatalog
import id.modeanak.core.AppMode
import id.modeanak.core.DndController
import id.modeanak.core.DnsProviders
import id.modeanak.core.HistoryStore
import id.modeanak.core.Prefs
import id.modeanak.core.SessionController
import id.modeanak.core.SessionLimits
import id.modeanak.core.SessionStore
import id.modeanak.core.TimeText
import id.modeanak.guard.AdminReceiver
import id.modeanak.guard.GuardService
import id.modeanak.guard.GuardSwitch

/** Beranda orang tua: atur durasi, cek persiapan, mulai sesi. */
class MainActivity : Activity() {

    companion object {
        const val EXTRA_SESSION_ENDED = "session_ended"
        private const val REQ_VPN = 10
        private const val REQ_NOTIF = 11
    }

    private lateinit var prefs: Prefs
    private var minutes = 30
    private var startAfterVpn = false
    private var startAfterGuard = false
    private var createPinSheet: Sheet? = null
    private var restrictedSheet: Sheet? = null
    /** Orang tua baru saja dikirim ke halaman Aksesibilitas; cek hasilnya saat kembali. */
    private var awaitingGuard = false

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
            Toast.makeText(this, "Sesi anak selesai. $deviceNounCap kembali normal.", Toast.LENGTH_LONG).show()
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
        if (!prefs.hasPin && createPinSheet?.isShowing != true) {
            createPinSheet = PinGate.create(this, cancelable = false) { render() }
        }
        if (awaitingGuard) {
            awaitingGuard = false
            if (GuardService.isEnabled(this)) {
                restrictedSheet?.dismiss()
                if (startAfterGuard) {
                    startAfterGuard = false
                    startSession()
                    return
                }
                Toast.makeText(this, "Penjaga Akses aktif.", Toast.LENGTH_SHORT).show()
            } else if (DeviceInfo.hasRestrictedSettings && restrictedSheet?.isShowing != true) {
                restrictedSheet = restrictedSettingSheet(
                    onOpenAppInfo = { openAppDetails() },
                    onOpenAccessibility = { goToAccessibility() },
                ).show()
            }
        }
    }

    private fun render() {
        val state = ParentHomeState(
            minutes = minutes,
            steps = steps(),
            appsSummary = if (prefs.appMode == AppMode.ALL) {
                "Semua aplikasi"
            } else {
                "${prefs.allowedPackages.count { AppCatalog.isInstalled(this, it) }} dipilih"
            },
            historyCount = HistoryStore(this).all().size,
            filterName = if (prefs.adFilterEnabled) DnsProviders.byId(prefs.dnsProvider).name else "Filter mati",
        )
        val actions = ParentHomeActions(
            onMinutes = { minutes = it },
            onStart = { tryStart() },
            onApps = { PinGate.ask(this) { startActivity(Intent(this, AppPickerActivity::class.java)) } },
            onSettings = { PinGate.ask(this) { startActivity(Intent(this, SettingsActivity::class.java)) } },
            onHistory = { startActivity(Intent(this, HistoryActivity::class.java)) },
            onAskMinutes = { apply ->
                durationSheet("Durasi sesi", "Mau main berapa lama?", SessionLimits.MAX_SESSION_MINUTES) { apply(it) }.show()
            },
        )
        setContentView(buildParentHome(state, actions))
    }

    // ---------- Persiapan ----------

    private fun steps(): List<StepUi> {
        val list = mutableListOf<StepUi>()
        val guardOn = GuardService.isEnabled(this)
        val onlyInSession = prefs.guardOnlyInSession
        val guardReady = guardOn || (onlyInSession && prefs.guardSetupDone)
        list += StepUi(
            Glyph.Kind.SHIELD, "Penjaga Akses",
            when {
                !guardReady -> "Menjaga aplikasi, waktu, dan Shorts selama sesi."
                !onlyInSession -> "Aktif. Menjaga aplikasi, waktu, dan Shorts selama sesi."
                GuardSwitch.canSwitch(this) -> "Siap. Menyala otomatis saat sesi, aplikasi bank tetap jalan."
                else -> "Siap. Dinyalakan saat sesi dimulai, aplikasi bank tetap jalan."
            },
            guardReady, true, "Aktifkan",
        ) { openAccessibility() }
        val openApps = { PinGate.ask(this) { startActivity(Intent(this, AppPickerActivity::class.java)) } }
        if (prefs.appMode == AppMode.ALL) {
            list += StepUi(
                Glyph.Kind.APPS, "Aplikasi untuk anak",
                "Semua boleh, kecuali toko aplikasi, Pengaturan, serta bank & belanja.",
                true, false, null,
            ) { openApps() }
        } else {
            val allowedCount = prefs.allowedPackages.count { AppCatalog.isInstalled(this, it) }
            list += StepUi(
                Glyph.Kind.APPS, "Aplikasi untuk anak",
                if (allowedCount > 0) "$allowedCount aplikasi dipilih." else "Pilih game dan aplikasi yang boleh dibuka.",
                allowedCount > 0, true, "Pilih",
            ) { openApps() }
        }
        if (prefs.adFilterEnabled) {
            list += StepUi(
                Glyph.Kind.FILTER, "Filter iklan",
                "VPN lokal untuk menahan iklan dan situs berbahaya.",
                vpnReady(), false, "Izinkan",
            ) { requestVpn(false) }
        }
        if (prefs.useDnd) {
            list += StepUi(
                Glyph.Kind.MOON, "Jangan Ganggu",
                "Notifikasi chat tidak muncul di layar anak.",
                DndController.hasAccess(this), false, "Izinkan",
            ) { safeStart(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list += StepUi(
                Glyph.Kind.BELL, "Notifikasi sisa waktu",
                "Sisa waktu tampil di bilah notifikasi.",
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
                false, "Izinkan",
            ) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF) }
        }
        list += StepUi(
            Glyph.Kind.DEVICE, "Cegah uninstall",
            "Mode Anak tidak bisa dihapus diam-diam.",
            isAdminActive(), false, "Aktifkan",
        ) { requestAdmin() }
        if (DeviceInfo.isXiaomi) {
            list += StepUi(
                Glyph.Kind.BOLT, "Izin khusus HyperOS",
                "Supaya penjaga tidak dimatikan sistem.",
                prefs.hyperosDone, false, "Atur",
            ) { showHyperOsSteps() }
        }
        return list
    }

    // ---------- Mulai sesi ----------

    private fun tryStart() {
        val missing = steps().filter { it.required && !it.done }
        if (missing.isNotEmpty()) {
            Sheet(this)
                .icon(Glyph.Kind.SHIELD, Palette.CORAL_SOFT, Palette.CORAL)
                .title("Sedikit lagi.")
                .message("Selesaikan dulu langkah wajib ini sebelum memulai sesi:")
                .content(numberedSteps(missing.map { it.title }))
                .action("Oke, mengerti")
                .show()
            return
        }
        if (prefs.adFilterEnabled && !vpnReady()) {
            Sheet(this)
                .icon(Glyph.Kind.FILTER)
                .title("Filter iklan belum diizinkan.")
                .message("Izinkan VPN lokal Mode Anak supaya iklan di game tidak membuka Play Store atau situs aneh.")
                .action("Izinkan filter") { requestVpn(true) }
                .action("Mulai tanpa filter", Btn.TEXT) { startSession() }
                .show()
            return
        }
        startSession()
    }

    private fun startSession() {
        // Di luar sesi penjaga mati (supaya aplikasi bank jalan). Nyalakan lagi sebelum sesi dimulai.
        if (!GuardService.isEnabled(this) && !GuardSwitch.enable(this)) {
            askGuardOn()
            return
        }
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
        guardSetupSheet(
            xiaomi = DeviceInfo.isXiaomi,
            restricted = DeviceInfo.hasRestrictedSettings,
            onOpenAccessibility = { goToAccessibility() },
        ).show()
    }

    private fun goToAccessibility() {
        // Orang tua sedang menyiapkan sesi: penjaga jangan langsung mati sendiri.
        prefs.guardHoldUntil = System.currentTimeMillis() + 10 * 60_000L
        awaitingGuard = safeStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun askGuardOn() {
        Sheet(this)
            .icon(Glyph.Kind.SHIELD)
            .eyebrow("Sebelum mulai")
            .title("Nyalakan Penjaga Akses.")
            .message(
                "Supaya aplikasi bank tetap bisa dibuka, penjaga hanya menyala selama sesi. " +
                    "Buka Aksesibilitas, pilih Mode Anak, lalu nyalakan. Setelah kembali ke sini, sesi langsung dimulai.",
            )
            .note("Biar menyala otomatis tanpa langkah ini, lihat Pengaturan → Penjaga Akses.")
            .action("Buka Aksesibilitas") {
                startAfterGuard = true
                goToAccessibility()
            }
            .action("Batal", Btn.TEXT) { startAfterGuard = false }
            .show()
    }

    private fun showHyperOsSteps() {
        Sheet(this)
            .icon(Glyph.Kind.BOLT)
            .eyebrow("Khusus Xiaomi")
            .title("Izin khusus HyperOS.")
            .content(
                numberedSteps(
                    listOf(
                        "Autostart: aktifkan untuk Mode Anak.",
                        "Info aplikasi → Penghemat baterai → \"Tanpa batasan\".",
                        "Info aplikasi → Izin lainnya → \"Tampilkan jendela pop-up saat berjalan di latar belakang\" → Izinkan.",
                        "Di layar Terbaru, tahan kartu Mode Anak → ikon gembok.",
                    ),
                ),
            )
            .action("Buka Autostart", Btn.OUTLINE, dismiss = false) { openAutostart() }
            .action("Buka Izin lainnya", Btn.OUTLINE, dismiss = false) { openOtherPermissions() }
            .action("Sudah saya atur") {
                prefs.hyperosDone = true
                render()
            }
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
