package id.modeanak.ui

import android.app.Activity
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import id.modeanak.core.AppCatalog
import id.modeanak.core.AppMode
import id.modeanak.core.AppRules
import id.modeanak.core.Prefs

data class PickerApp(val pkg: String, val label: String, val icon: Drawable?, val risk: AppCatalog.Risk?)

/** Halaman aplikasi anak (dipisah dari Activity supaya bisa dipratinjau). */
class AppPickerPage(
    private val ctx: Context,
    private val showYoutubeTip: Boolean,
    private val rules: () -> AppRules,
    private val onMode: (AppMode) -> Unit,
    private val onToggle: (PickerApp) -> Unit,
    onBack: () -> Unit,
) {
    private val page = ctx.page(spacingDp = 18)
    val root: View get() = page.root
    private val modeBox = ctx.vbox(10)
    private val tips = ctx.vbox(12)
    private val hint: TextView = ctx.heading("", 17f)
    private val status: TextView = ctx.text("Memuat daftar aplikasi…", 14f, Palette.MUTED, W.SEMI)
    private val list = ctx.surface(0, 8, 28f)
    private var apps: List<PickerApp> = emptyList()
    private var filter = ""

    init {
        val col = page.column
        col.addView(
            ctx.subpageHeader("Orang tua", "Aplikasi anak.", "Atur aplikasi apa saja yang boleh dibuka anak selama sesi.", onBack),
            matchWrap(),
        )
        col.addView(ctx.eyebrow("Mode akses"))
        col.addView(modeBox, matchWrap())
        col.addView(tips, matchWrap())

        val search = ctx.hbox(10).apply {
            background = rounded(Palette.SURFACE, ctx.dpf(999f), Palette.LINE, ctx.dp(1))
            setPadding(ctx.dp(18), 0, ctx.dp(18), 0)
            minimumHeight = ctx.dp(54)
        }
        search.addView(ImageView(ctx).apply { setImageDrawable(Glyph(Glyph.Kind.SEARCH, Palette.MUTED, ctx.dpf(2f), ctx.dp(20))) })
        search.addView(
            EditText(ctx).apply {
                hint = "Cari aplikasi"
                setHintTextColor(Palette.FAINT)
                setTextColor(Palette.INK)
                textSize = 15.5f
                typeface = Fonts.get(ctx, W.MED)
                setSingleLine()
                background = null
                setPadding(0, ctx.dp(14), 0, ctx.dp(14))
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        filter = s?.toString()?.trim()?.lowercase() ?: ""
                        renderList()
                    }
                })
            },
            weighted(),
        )
        val listHead = ctx.vbox(4)
        listHead.addView(hint, matchWrap())
        listHead.addView(status, matchWrap())
        col.addView(listHead, matchWrap().apply { topMargin = ctx.dp(8) })
        col.addView(search, matchWrap())
        col.addView(list, matchWrap())
        refresh()
    }

    fun setApps(apps: List<PickerApp>) {
        this.apps = apps
        renderList()
    }

    /** Gambar ulang semuanya (setelah mode berubah). */
    fun refresh() {
        val mode = rules().mode
        modeBox.removeAllViews()
        modeBox.addView(
            ctx.choiceCard(
                "Semua aplikasi", ctx.tag("Default", Palette.LIME, Palette.INK),
                "Anak bebas membuka aplikasi di ${ctx.deviceNoun} ini. Toko aplikasi, pemasangan aplikasi, Pengaturan, dan aplikasi belanja/bayar tetap butuh PIN.",
                mode == AppMode.ALL,
            ) { onMode(AppMode.ALL) },
            matchWrap(),
        )
        modeBox.addView(
            ctx.choiceCard(
                "Hanya yang dipilih", null,
                "Paling ketat: anak hanya bisa membuka aplikasi yang kamu centang.",
                mode == AppMode.LISTED,
            ) { onMode(AppMode.LISTED) },
            matchWrap(),
        )
        tips.removeAllViews()
        tips.addView(
            ctx.tipBanner(
                if (mode == AppMode.ALL) {
                    "Iklan di game kadang membuka Play Store. Play Store dan pemasangan aplikasi selalu terkunci, jadi anak tidak bisa memasang apa pun tanpa PIN."
                } else {
                    "Iklan di game kadang membuka Play Store atau browser. Selama keduanya tidak dipilih, iklan itu tertahan layar kunci."
                },
            ),
            matchWrap(),
        )
        if (showYoutubeTip) {
            tips.addView(
                ctx.tipBanner(
                    "Untuk anak 5–8 tahun, YouTube Kids lebih aman. Kalau YouTube biasa dibuka, Shorts otomatis ditutup dan filter keluarga menyalakan Mode Terbatas.",
                ),
                matchWrap(),
            )
        }
        hint.text = if (mode == AppMode.ALL) "Matikan yang tidak boleh dibuka." else "Centang yang boleh dibuka."
        renderList()
    }

    fun renderList() {
        val r = rules()
        val allowed = apps.filter { r.allows(it.pkg) }.map { it.pkg }.toSet()
        status.text = when {
            apps.isEmpty() -> "Memuat daftar aplikasi…"
            r.mode == AppMode.ALL -> "${allowed.size} boleh dibuka  ·  ${apps.size - allowed.size} dikunci"
            else -> "${allowed.size} dipilih  ·  ${apps.size} aplikasi terpasang"
        }
        list.removeAllViews()
        val shown = apps.filter { filter.isEmpty() || it.label.lowercase().contains(filter) }
            .sortedWith(
                compareBy<PickerApp>({ if (r.mode == AppMode.ALL) it.pkg in allowed else it.pkg !in allowed }, { it.label.lowercase() }),
            )
        shown.forEachIndexed { i, app ->
            if (i > 0) list.addView(View(ctx).apply { setBackgroundColor(Palette.LINE) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                leftMargin = ctx.dp(74)
            })
            list.addView(row(app, app.pkg in allowed), matchWrap())
        }
        if (shown.isEmpty() && apps.isNotEmpty()) {
            list.addView(ctx.body("Tidak ada yang cocok.", 15f).apply { setPadding(ctx.dp(14), ctx.dp(14), ctx.dp(14), ctx.dp(14)) })
        }
    }

    private fun row(app: PickerApp, checked: Boolean): View {
        val r = ctx.dpf(20f)
        val row = ctx.hbox(14).apply {
            setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(12))
            background = ripple(rounded(0, r), r)
            isClickable = true
            setOnClickListener { onToggle(app) }
        }
        row.addView(ImageView(ctx).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(ctx.dp(46), ctx.dp(46)))
        val texts = ctx.vbox(5)
        texts.addView(ctx.text(app.label, 15.5f, Palette.INK, W.SEMI).singleLineEllipsis(), matchWrap())
        val risk = app.risk
        if (risk != null) {
            texts.addView(
                if (risk.blockedByDefault) {
                    ctx.tag(risk.tag, Palette.DANGER_SOFT, Palette.DANGER, Glyph.Kind.LOCK)
                } else {
                    ctx.tag(risk.tag, Palette.SUNKEN, Palette.INK)
                },
                wrap(),
            )
        }
        row.addView(texts, weighted())
        row.addView(ctx.checkDot(checked), LinearLayout.LayoutParams(ctx.dp(30), ctx.dp(30)))
        return row
    }
}

fun Context.tipBanner(message: String): View {
    val tip = hbox(12).apply {
        background = rounded(Palette.LIME_SOFT, dpf(20f))
        setPadding(dp(16), dp(14), dp(16), dp(14))
        gravity = Gravity.TOP
    }
    tip.addView(badge(Glyph.Kind.SPARK, Palette.LIME, Palette.INK, 30, 14))
    tip.addView(body(message, 13.5f, Palette.INK), weighted())
    return tip
}

/** Orang tua mengatur aplikasi yang boleh dibuka anak. */
class AppPickerActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var pageView: AppPickerPage
    private var scan = AppCatalog.Scan.EMPTY

    private fun rules(): AppRules = AppCatalog.rules(this, prefs, scan)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val showTip = AppCatalog.isInstalled(this, AppCatalog.YOUTUBE) || AppCatalog.isInstalled(this, AppCatalog.YOUTUBE_KIDS)
        pageView = AppPickerPage(
            this, showTip,
            rules = { rules() },
            onMode = { setMode(it) },
            onToggle = { toggle(it) },
            onBack = { finish() },
        )
        setContentView(pageView.root)

        Thread {
            val sc = AppCatalog.scan(this)
            val loaded = AppCatalog.launchable(this).map { PickerApp(it.pkg, it.label, it.icon, AppCatalog.risk(it.pkg, sc)) }
            runOnUiThread {
                if (!isFinishing) {
                    scan = sc
                    pageView.setApps(loaded)
                }
            }
        }.start()
    }

    private fun setMode(mode: AppMode) {
        if (mode == prefs.appMode) return
        prefs.appMode = mode
        pageView.refresh()
    }

    private fun toggle(app: PickerApp) {
        val r = rules()
        val now = r.allows(app.pkg)
        val risk = app.risk
        if (!now && risk != null) {
            Sheet.confirm(
                this, Glyph.Kind.LOCK, "Izinkan ${app.label}?",
                "${risk.tag}: ${risk.detail.replaceFirstChar { it.lowercase() }}. Yakin aplikasi ini boleh dibuka anak?",
                yes = "Tetap izinkan", no = "Jangan",
            ) { save(rules().set(app.pkg, true)) }
        } else {
            save(r.set(app.pkg, !now))
        }
    }

    private fun save(r: AppRules) {
        prefs.saveRules(r)
        pageView.renderList()
    }
}
