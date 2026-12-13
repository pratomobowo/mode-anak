package id.modeanak.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import id.modeanak.core.SessionLimits
import id.modeanak.core.TimeText

data class StepUi(
    val icon: Glyph.Kind,
    val title: String,
    val desc: String,
    val done: Boolean,
    val required: Boolean,
    val action: String?,
    val onAction: (() -> Unit)?,
)

data class ParentHomeState(
    val minutes: Int,
    val steps: List<StepUi>,
    /** Ringkasan untuk ubin "Aplikasi anak", mis. "Semua aplikasi" atau "6 dipilih". */
    val appsSummary: String,
    val historyCount: Int,
    val filterName: String,
)

class ParentHomeActions(
    val onMinutes: (Int) -> Unit,
    val onStart: () -> Unit,
    val onApps: () -> Unit,
    val onSettings: () -> Unit,
    val onHistory: () -> Unit,
    /** Buka papan ketik durasi; panggil fungsi yang diberikan dengan menit hasil ketikan. */
    val onAskMinutes: ((Int) -> Unit) -> Unit = {},
)

private val PRESETS = listOf(15, 30, 45, 60, 90)

/** Beranda orang tua. */
fun Context.buildParentHome(state: ParentHomeState, a: ParentHomeActions): View {
    val p = page(maxWidthDp = if (isWide) 1180 else 760, spacingDp = 22)
    val col = p.column

    // Bilah atas
    val top = hbox(12)
    top.addView(brandMark(), weighted())
    top.addView(tag("Versi keluarga", Palette.SURFACE, Palette.INK, Glyph.Kind.SHIELD).apply {
        background = rounded(Palette.SURFACE, dpf(999f), Palette.LINE, dp(1))
    })
    col.addView(top, matchWrap())

    val hero = sessionHero(state.minutes, a)
    val checklist = checklistCard(state.steps)
    val tiles = quickTiles(state, a)

    if (isWide) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            dividerDrawable = spacer(dp(22))
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        }
        row.isBaselineAligned = false
        val left = vbox(22)
        left.addView(hero, matchWrap())
        left.addView(tiles, matchWrap())
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(checklist, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        col.addView(row, matchWrap())
    } else {
        col.addView(hero, matchWrap())
        col.addView(checklist, matchWrap())
        col.addView(tiles, matchWrap())
    }

    val foot = hbox(8)
    foot.addView(android.widget.ImageView(this).apply { setImageDrawable(Glyph(Glyph.Kind.SHIELD, Palette.FAINT, dpf(1.8f), dp(16))) })
    foot.addView(body("Semua data hanya tersimpan di $deviceNoun ini. Tanpa akun, tanpa server.", 12.5f, Palette.FAINT), weighted())
    col.addView(foot, matchWrap())
    return p.root
}

private fun Context.sessionHero(initial: Int, a: ParentHomeActions): View {
    var minutes = initial
    val compact = isCompact
    val panel = inkPanel(18, if (compact) 24 else 32, if (compact) 30f else 36f)
    panel.addView(eyebrow("Sesi baru", Palette.LIME))
    panel.addView(display("Pinjamkan $deviceNoun,\ntanpa was-was.", 36f, Palette.WHITE), matchWrap())
    panel.addView(
        body("Waktu terukur, pasang aplikasi wajib PIN, dan iklan nyasar ditahan.", 15f, Palette.WHITE_70),
        matchWrap(),
    )

    // Angka durasi besar dengan tombol − / +
    val number = display("$minutes", if (compact) 88f else 104f, Palette.WHITE).apply {
        gravity = Gravity.CENTER
        val r = dpf(28f)
        background = ripple(rounded(0, r), r, 0x33FFFFFF)
        isClickable = true
        contentDescription = "Ketik durasi sendiri"
    }
    val unit = text("menit", 16f, Palette.WHITE_50, W.SEMI).apply { gravity = Gravity.CENTER }
    val chips = hbox(8).apply { gravity = Gravity.CENTER }
    lateinit var set: (Int) -> Unit

    fun renderChips() {
        chips.removeAllViews()
        unit.text = if (minutes >= 60) "menit · ${TimeText.minutesLabel(minutes)}" else "menit"
        for (m in PRESETS) {
            val selected = m == minutes
            chips.addView(
                pill("$m", if (selected) Btn.LIME else Btn.ON_DARK, heightDp = 40, textSize = 14f) { set(m) }
                    .apply { if (compact) setPadding(0, dp(6), 0, dp(6)) else minWidth = dp(64) },
                if (compact) weighted() else wrap(),
            )
        }
        // Chip pensil: ketik durasi sendiri. Menyala kalau durasi bukan salah satu pilihan cepat.
        val custom = minutes !in PRESETS
        val r = dpf(20f)
        chips.addView(
            android.widget.ImageView(this).apply {
                background = ripple(
                    rounded(if (custom) Palette.LIME else Palette.WHITE_12, r, if (custom) 0 else Palette.WHITE_20, if (custom) 0 else dp(1) + 1),
                    r,
                    0x33FFFFFF,
                )
                setImageDrawable(Glyph(Glyph.Kind.EDIT, if (custom) Palette.INK else Palette.WHITE, dpf(2f), dp(18)))
                scaleType = android.widget.ImageView.ScaleType.CENTER
                isClickable = true
                contentDescription = "Ketik durasi sendiri"
                setOnClickListener { a.onAskMinutes { set(it) } }
            },
            if (compact) LinearLayout.LayoutParams(0, dp(40), 1f) else LinearLayout.LayoutParams(dp(64), dp(40)),
        )
    }

    set = { m ->
        minutes = m.coerceIn(SessionLimits.MIN_MINUTES, SessionLimits.MAX_SESSION_MINUTES)
        number.text = "$minutes"
        a.onMinutes(minutes)
        renderChips()
    }
    number.setOnClickListener { a.onAskMinutes { set(it) } }

    val dial = hbox(0).apply { gravity = Gravity.CENTER_VERTICAL }
    val dialBtn = if (compact) 52 else 60
    dial.addView(circleButton(Glyph.Kind.MINUS, Btn.ON_DARK, dialBtn) { set(minutes - 5) })
    val center = vbox(2).apply { gravity = Gravity.CENTER_HORIZONTAL }
    center.addView(number, matchWrap())
    center.addView(unit, matchWrap())
    dial.addView(center, weighted())
    dial.addView(circleButton(Glyph.Kind.PLUS, Btn.ON_DARK, dialBtn) { set(minutes + 5) })
    panel.addView(dial, matchWrap().apply { topMargin = dp(10) })
    renderChips()
    panel.addView(chips, matchWrap())

    panel.addView(
        pill("Mulai sesi", Btn.LIME, trailing = Glyph.Kind.ARROW_RIGHT, heightDp = 64, textSize = 17.5f) { a.onStart() },
        matchWrap().apply { topMargin = dp(10) },
    )
    val note = hbox(10).apply { gravity = Gravity.TOP }
    note.addView(android.widget.ImageView(this).apply { setImageDrawable(Glyph(Glyph.Kind.LOCK, Palette.WHITE_50, dpf(1.8f), dp(16))) })
    note.addView(
        body("Layar terkunci otomatis saat waktu habis. Peringatan muncul 5 dan 1 menit sebelumnya.", 12.5f, Palette.WHITE_50),
        weighted(),
    )
    panel.addView(note, matchWrap())
    return panel
}

private fun Context.checklistCard(steps: List<StepUi>): View {
    val card = surface(16, 24, 30f)
    val done = steps.count { it.done }
    val head = hbox(12).apply { gravity = Gravity.BOTTOM }
    val titles = vbox(6)
    titles.addView(eyebrow("Persiapan"))
    titles.addView(heading(if (done == steps.size) "Semua siap dipakai." else "Siapkan sekali saja.", 22f))
    head.addView(titles, weighted())
    val score = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM; isBaselineAligned = false }
    score.addView(display("$done", 34f))
    score.addView(text("/${steps.size}", 16f, Palette.FAINT, W.BOLD).apply { setPadding(dp(2), 0, 0, dp(4)) })
    head.addView(score)
    card.addView(head, matchWrap())
    card.addView(SegmentsView(this).apply { total = steps.size; this.done = done }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)))

    val list = vbox(0)
    steps.forEachIndexed { i, s ->
        if (i > 0) list.addView(divider())
        list.addView(stepRow(s), matchWrap())
    }
    card.addView(list, matchWrap())

    val tip = hbox(12).apply {
        background = rounded(Palette.LIME_SOFT, dpf(18f))
        setPadding(dp(14), dp(12), dp(14), dp(12))
        gravity = Gravity.TOP
    }
    tip.addView(badge(Glyph.Kind.SPARK, Palette.LIME, Palette.INK, 30, 14))
    tip.addView(
        body("Tambahan: di Play Store aktifkan Setelan → Autentikasi → \"Wajibkan autentikasi untuk pembelian\".", 13f, Palette.INK),
        weighted(),
    )
    card.addView(tip, matchWrap())
    return card
}

private fun Context.stepRow(s: StepUi): View {
    val compact = isCompact
    val row = hbox(14).apply {
        gravity = if (compact) Gravity.TOP else Gravity.CENTER_VERTICAL
        setPadding(0, dp(14), 0, dp(14))
    }
    row.addView(
        when {
            s.done -> badge(Glyph.Kind.CHECK, Palette.LIME, Palette.INK, 42, 18)
            s.required -> badge(s.icon, Palette.CORAL_SOFT, Palette.CORAL, 42, 20)
            else -> badge(s.icon, Palette.SUNKEN, Palette.INK, 42, 20)
        },
    )
    val texts = vbox(4)
    val tag = if (s.required && !s.done) tag("Wajib", Palette.CORAL_SOFT, Palette.CORAL) else null
    texts.addView(titleWithTag(text(s.title, 15.5f, Palette.INK, W.SEMI), tag), wrap())
    texts.addView(body(s.desc, 13f), matchWrap())
    row.addView(texts, weighted())

    val act = s.onAction
    val button = if (!s.done && s.action != null && act != null) {
        pill(s.action, if (s.required) Btn.INK else Btn.OUTLINE, heightDp = 40, textSize = 13.5f) { act() }
    } else {
        null
    }
    when {
        s.done -> row.addView(text("Siap", 13f, Palette.LIME_DEEP, W.BOLD).apply { if (compact) setPadding(0, dp(12), 0, 0) })
        button != null && compact -> texts.addView(button, wrap().apply { topMargin = dp(8) })
        button != null -> row.addView(button)
    }
    return row
}

private fun Context.quickTiles(state: ParentHomeState, a: ParentHomeActions): View {
    if (isCompact) {
        // HP: satu kartu berisi tiga baris, supaya teks tidak terpotong.
        val card = surface(0, 8, 28f)
        val items = listOf(
            Triple(Glyph.Kind.APPS, "Aplikasi anak", state.appsSummary) to a.onApps,
            Triple(Glyph.Kind.SLIDERS, "Pengaturan", state.filterName) to a.onSettings,
            Triple(Glyph.Kind.CHART, "Riwayat", "${state.historyCount} sesi") to a.onHistory,
        )
        items.forEachIndexed { i, (info, onClick) ->
            if (i > 0) card.addView(divider(), matchWrap().apply { leftMargin = dp(70); height = 1 })
            val r = dpf(20f)
            val row = hbox(14).apply {
                background = ripple(rounded(0, r), r)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
            }
            row.addView(badge(info.first, Palette.INK, Palette.LIME, 40, 18))
            val texts = vbox(2)
            texts.addView(text(info.second, 15.5f, Palette.INK, W.BOLD).singleLineEllipsis(), matchWrap())
            texts.addView(body(info.third, 13f).singleLineEllipsis(), matchWrap())
            row.addView(texts, weighted())
            row.addView(android.widget.ImageView(this).apply { setImageDrawable(Glyph(Glyph.Kind.ARROW_RIGHT, Palette.FAINT, dpf(2f), dp(18))) })
            card.addView(row, matchWrap())
        }
        return card
    }
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        isBaselineAligned = false
        dividerDrawable = spacer(dp(14))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
    row.addView(tile(Glyph.Kind.APPS, "Aplikasi anak", state.appsSummary) { a.onApps() }, weighted())
    row.addView(tile(Glyph.Kind.SLIDERS, "Pengaturan", state.filterName) { a.onSettings() }, weighted())
    row.addView(tile(Glyph.Kind.CHART, "Riwayat", "${state.historyCount} sesi") { a.onHistory() }, weighted())
    return row
}

private fun Context.tile(icon: Glyph.Kind, title: String, sub: String, onClick: () -> Unit): View {
    val r = dpf(26f)
    val t = vbox(14).apply {
        background = ripple(rounded(Palette.SURFACE, r, Palette.LINE, dp(1)), r)
        setPadding(dp(18), dp(18), dp(18), dp(18))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }
    val top = hbox(0)
    top.addView(badge(icon, Palette.INK, Palette.LIME, 40, 18))
    top.addView(View(this), flex())
    top.addView(android.widget.ImageView(this).apply { setImageDrawable(Glyph(Glyph.Kind.ARROW_RIGHT, Palette.FAINT, dpf(2f), dp(18))) })
    t.addView(top, matchWrap())
    val texts = vbox(3)
    texts.addView(text(title, 15.5f, Palette.INK, W.BOLD).singleLineEllipsis())
    texts.addView(body(sub, 13f).singleLineEllipsis())
    t.addView(texts, matchWrap())
    return t
}
