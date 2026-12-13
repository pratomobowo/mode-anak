package id.modeanak.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedDispatcher
import id.modeanak.core.AppCatalog
import id.modeanak.core.Prefs
import id.modeanak.core.SessionController
import id.modeanak.core.SessionStore
import id.modeanak.core.TimeText
import id.modeanak.guard.GuardService

/** Beranda anak: hanya aplikasi yang diizinkan + sisa waktu. */
class KidHomeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var session: SessionStore
    private lateinit var prefs: Prefs
    private lateinit var timeText: TextView
    private lateinit var timeBar: TimeBarView
    private lateinit var grid: LinearLayout
    private lateinit var timeUpBox: View
    private var shownApps: Set<String> = emptySet()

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
        buildUi()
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
        val apps = prefs.allowedPackages + session.tempAllowed
        if (apps != shownApps) fillGrid(apps)
        handler.post(ticker)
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

    private fun buildUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(Palette.KID_BG) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(20), dp(28), dp(12))
        }

        val top = vbox(8)
        top.addView(label("Halo! Mau main apa hari ini? 👋", 28f, Palette.TEXT, bold = true))
        timeText = label("", 20f, Palette.PRIMARY_DARK, bold = true)
        top.addView(timeText)
        timeBar = TimeBarView(this)
        top.addView(timeBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)))
        page.addView(top, matchWrap())

        grid = vbox(16).apply { setPadding(0, dp(24), 0, dp(24)) }
        val scroll = ScrollView(this).apply { addView(grid, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) }
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val parentBtn = button("🔒 Orang tua (tekan lama)", BtnStyle.GHOST) { }.apply {
            textSize = 14f
            alpha = 0.75f
            setOnClickListener { android.widget.Toast.makeText(this@KidHomeActivity, "Tekan lama tombol ini", android.widget.Toast.LENGTH_SHORT).show() }
            setOnLongClickListener {
                PinGate.ask(this@KidHomeActivity) { parentMenu() }
                true
            }
        }
        page.addView(parentBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.END })

        root.addView(page, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Cadangan kalau Penjaga Akses mati: tetap tampilkan "waktu habis" di sini.
        timeUpBox = vbox(16).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Palette.DARK_BG)
            isClickable = true
            visibility = View.GONE
            addView(label("⏰", 64f, Color.WHITE).apply { gravity = Gravity.CENTER }, matchWrap())
            addView(label("Waktu main sudah habis", 26f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }, matchWrap())
            addView(label("Kembalikan tablet ke orang tua ya 😊", 17f, 0xCCFFFFFF.toInt()).apply { gravity = Gravity.CENTER }, matchWrap())
            addView(
                button("Orang tua", BtnStyle.ON_DARK) { PinGate.ask(this@KidHomeActivity) { parentMenu() } },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL },
            )
        }
        root.addView(timeUpBox, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.padForSystemBars()
        setContentView(root)
    }

    private fun fillGrid(apps: Set<String>) {
        shownApps = apps
        grid.removeAllViews()
        val entries = apps.filter { AppCatalog.isInstalled(this, it) }
            .map { AppCatalog.Entry(it, AppCatalog.label(this, it), AppCatalog.icon(this, it)) }
            .sortedBy { it.label.lowercase() }
        if (entries.isEmpty()) {
            grid.addView(label("Belum ada aplikasi. Minta orang tua menambahkan dulu ya.", 18f, Palette.MUTED))
            return
        }
        val widthDp = resources.configuration.screenWidthDp - 56
        val cols = (widthDp / 150).coerceIn(3, 8)
        entries.chunked(cols).forEach { rowItems ->
            val row = hbox(16).apply { gravity = Gravity.TOP }
            rowItems.forEach { row.addView(tile(it), weighted()) }
            repeat(cols - rowItems.size) { row.addView(View(this), weighted()) }
            grid.addView(row, matchWrap())
        }
    }

    private fun tile(e: AppCatalog.Entry): View {
        val t = vbox(8).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(16), dp(8), dp(14))
            val r = dpf(24f)
            background = ripple(rounded(Palette.CARD, r), r)
            isClickable = true
            setOnClickListener { launch(e.pkg) }
        }
        t.addView(ImageView(this).apply { setImageDrawable(e.icon) }, LinearLayout.LayoutParams(dp(72), dp(72)))
        t.addView(
            label(e.label, 15f, Palette.TEXT, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            },
            matchWrap(),
        )
        return t
    }

    private fun launch(pkg: String) {
        if (session.timeUp) return
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(i)
            session.recordOpened(pkg)
        } catch (e: Exception) {
            android.widget.Toast.makeText(this, "Aplikasi tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateTime() {
        if (!session.active) {
            leave()
            return
        }
        val rem = session.remainingMs()
        val up = session.timeUp || rem <= 0L
        timeText.text = if (up) "Waktu habis" else "Sisa waktu: ${TimeText.remaining(rem)}"
        timeBar.fraction = rem.toFloat() / session.totalMs().toFloat()
        timeBar.barColor = when {
            rem <= 60_000L -> Palette.DANGER
            rem <= 5 * 60_000L -> Palette.WARN
            else -> Palette.PRIMARY
        }
        // Kalau Penjaga Akses tidak jalan, layar ini yang menahan anak.
        timeUpBox.visibility = if (up && GuardService.instance == null) View.VISIBLE else View.GONE
    }

    private fun parentMenu() {
        val options = arrayOf("Tambah 15 menit", "Tambah 30 menit", "Tambah 1 jam", "Akhiri sesi sekarang")
        AlertDialog.Builder(this)
            .setTitle("Pilihan orang tua")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> SessionController.extend(this, 15)
                    1 -> SessionController.extend(this, 30)
                    2 -> SessionController.extend(this, 60)
                    3 -> {
                        SessionController.end(this)
                        leave(ended = true)
                    }
                }
                updateTime()
            }
            .setNegativeButton("Batal", null)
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
