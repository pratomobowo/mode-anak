package id.modeanak.ui

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import id.modeanak.core.AppCatalog
import id.modeanak.core.Prefs

/** Orang tua memilih aplikasi/game yang boleh dibuka anak. */
class AppPickerActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private var entries: List<AppCatalog.Entry> = emptyList()
    private var browsers: Set<String> = emptySet()
    private var filter = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val col = scrollPage()
        col.addView(pageHeader("Aplikasi anak", "Centang aplikasi dan game yang boleh dibuka selama sesi. Yang lain otomatis terkunci."))

        if (AppCatalog.isInstalled(this, AppCatalog.YOUTUBE) || AppCatalog.isInstalled(this, AppCatalog.YOUTUBE_KIDS)) {
            col.addView(
                tip(
                    "💡 Untuk anak 5–8 tahun, lebih aman pakai YouTube Kids. Kalau YouTube biasa diizinkan, " +
                        "Shorts diblokir otomatis dan filter keluarga mengaktifkan Mode Terbatas.",
                ),
            )
        }
        col.addView(tip("🎮 Iklan di game kadang membuka Play Store/browser. Selama Play Store dan browser tidak dicentang, iklan itu akan tertahan layar kunci."))

        val search = EditText(this).apply {
            hint = "Cari aplikasi…"
            setSingleLine()
            background = rounded(Palette.CARD, dpf(14f), Palette.LINE, dp(1))
            setPadding(dp(16), dp(12), dp(16), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    filter = s?.toString()?.trim()?.lowercase() ?: ""
                    renderList()
                }
            })
        }
        col.addView(search, matchWrap())
        status = label("Memuat daftar aplikasi…", 14f, Palette.MUTED)
        col.addView(status)
        list = card(0)
        col.addView(list, matchWrap())

        Thread {
            val loaded = AppCatalog.launchable(this)
            val b = AppCatalog.browsers(this)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                entries = loaded
                browsers = b
                renderList()
            }
        }.start()
    }

    private fun tip(text: String): View = label(text, 14f, Palette.PRIMARY_DARK).apply {
        background = rounded(Palette.PRIMARY_SOFT, dpf(14f))
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    private fun renderList() {
        val allowed = prefs.allowedPackages
        status.text = "${allowed.count { a -> entries.any { it.pkg == a } }} dipilih dari ${entries.size} aplikasi"
        list.removeAllViews()
        val shown = entries.filter { filter.isEmpty() || it.label.lowercase().contains(filter) }
        // Yang sudah dipilih tampil di atas.
        val sorted = shown.sortedWith(compareBy({ it.pkg !in allowed }, { it.label.lowercase() }))
        for ((i, e) in sorted.withIndex()) {
            if (i > 0) list.addView(View(this).apply { setBackgroundColor(Palette.LINE) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))
            list.addView(row(e, e.pkg in allowed), matchWrap())
        }
        if (sorted.isEmpty() && entries.isNotEmpty()) list.addView(label("Tidak ada yang cocok.", 15f, Palette.MUTED))
    }

    private fun row(e: AppCatalog.Entry, checked: Boolean): View {
        val risk = AppCatalog.risk(e.pkg, browsers)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        row.addView(ImageView(this).apply { setImageDrawable(e.icon) }, LinearLayout.LayoutParams(dp(44), dp(44)).apply { rightMargin = dp(14) })
        val texts = vbox(2)
        texts.addView(label(e.label, 16f, bold = true))
        if (risk != null) texts.addView(label("⚠️ $risk", 13f, Palette.DANGER))
        row.addView(texts, weighted())
        val cb = CheckBox(this).apply {
            isChecked = checked
            isClickable = false
            isFocusable = false
        }
        row.addView(cb, wrap())
        row.isClickable = true
        row.setOnClickListener {
            val now = e.pkg in prefs.allowedPackages
            if (!now && risk != null) {
                AlertDialog.Builder(this)
                    .setTitle("Izinkan ${e.label}?")
                    .setMessage("$risk.\n\nYakin aplikasi ini boleh dibuka anak?")
                    .setPositiveButton("Tetap izinkan") { _, _ -> setAllowed(e.pkg, true) }
                    .setNegativeButton("Jangan", null)
                    .show()
            } else {
                setAllowed(e.pkg, !now)
            }
        }
        return row
    }

    private fun setAllowed(pkg: String, allow: Boolean) {
        val cur = prefs.allowedPackages.toMutableSet()
        if (allow) cur += pkg else cur -= pkg
        prefs.allowedPackages = cur
        renderList()
    }
}
