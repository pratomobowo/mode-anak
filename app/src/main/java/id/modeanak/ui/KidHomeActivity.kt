package id.modeanak.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import android.window.OnBackInvokedDispatcher
import id.modeanak.core.AppCatalog
import id.modeanak.core.AppMode
import id.modeanak.core.Prefs
import id.modeanak.core.SessionController
import id.modeanak.core.SessionLimits
import id.modeanak.core.SessionStore
import id.modeanak.guard.GuardService

/** Beranda anak: hanya aplikasi yang diizinkan + sisa waktu. */
class KidHomeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var session: SessionStore
    private lateinit var prefs: Prefs
    private lateinit var view: KidHomeView
    private var shownKey: Any? = null

    private val ticker = object : Runnable {
        override fun run() {
            updateTime()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionStore(this)
        prefs = Prefs(this)
        view = KidHomeView(this, onLaunch = { launch(it) }, onParent = { PinGate.ask(this) { parentMenu() } })
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!session.active) {
            leave()
            return
        }
        loadApps()
        handler.post(ticker)
    }

    /** Daftar aplikasi di beranda anak: yang dicentang (mode daftar) atau semua yang tidak dikunci. */
    private fun loadApps() {
        val temp = session.tempAllowed
        val mode = prefs.appMode
        val key = listOf(mode, prefs.allowedPackages, prefs.blockedPackages, prefs.unblockedPackages, temp)
        if (key == shownKey) return
        shownKey = key
        Thread {
            val apps = if (mode == AppMode.LISTED) {
                (prefs.allowedPackages + temp)
                    .filter { AppCatalog.isInstalled(this, it) }
                    .map { KidApp(it, AppCatalog.label(this, it), AppCatalog.icon(this, it)) }
            } else {
                val rules = AppCatalog.rules(this, prefs)
                AppCatalog.launchable(this)
                    .filter { rules.allows(it.pkg) || it.pkg in temp }
                    .map { KidApp(it.pkg, it.label, it.icon) }
            }.sortedBy { it.label.lowercase() }
            runOnUiThread { if (!isFinishing && !isDestroyed) view.setApps(apps) }
        }.start()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    @Deprecated("Activity framework API")
    @Suppress("DEPRECATION", "MissingSuperCall")
    override fun onBackPressed() {
        // Tombol kembali sengaja tidak melakukan apa-apa di beranda anak.
    }

    private fun launch(pkg: String) {
        if (session.timeUp) return
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(i)
            session.recordOpened(pkg)
        } catch (e: Exception) {
            Toast.makeText(this, "Aplikasi tidak bisa dibuka", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateTime() {
        if (!session.active) {
            leave()
            return
        }
        // Kalau Penjaga Akses tidak jalan, layar ini yang menahan anak saat waktu habis.
        view.update(session.remainingMs(), session.totalMs(), session.timeUp, GuardService.instance == null)
    }

    private fun parentMenu() {
        Sheet(this)
            .icon(Glyph.Kind.USER)
            .eyebrow("Orang tua")
            .title("Atur sesi.")
            .action("Tambah 15 menit", Btn.LIME) { SessionController.extend(this, 15); updateTime() }
            .action("Tambah 30 menit", Btn.LIME) { SessionController.extend(this, 30); updateTime() }
            .action("Ketik waktu tambahan", Btn.OUTLINE) {
                durationSheet("Tambah waktu", "Tambah berapa lama?", SessionLimits.MAX_EXTEND_MINUTES) {
                    SessionController.extend(this, it)
                    updateTime()
                }.show()
            }
            .action("Akhiri sesi sekarang", Btn.INK) {
                SessionController.end(this)
                leave(ended = true)
            }
            .action("Batal", Btn.TEXT)
            .show()
    }

    private fun leave(ended: Boolean = false) {
        handler.removeCallbacks(ticker)
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(MainActivity.EXTRA_SESSION_ENDED, ended),
        )
        finish()
    }
}
