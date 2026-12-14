package id.modeanak.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

data class KidApp(val pkg: String, val label: String, val icon: Drawable?)

/** Beranda anak: kartu aplikasi warna-warni + cincin sisa waktu. */
class KidHomeView(
    ctx: Context,
    private val onLaunch: (String) -> Unit,
    private val onParent: () -> Unit,
) : FrameLayout(ctx) {

    private val ring = RingView(ctx).apply {
        trackColor = Palette.SUNKEN
        ringColor = Palette.INK
        strokePx = ctx.dpf(12f)
    }
    private val compact = ctx.isCompact
    private val ringNumber: TextView = ctx.display("", if (compact) 32f else 46f).apply { gravity = Gravity.CENTER }
    private val ringUnit: TextView = ctx.text("menit lagi", if (compact) 11.5f else 13f, Palette.MUTED, W.SEMI).apply { gravity = Gravity.CENTER }
    private val gap = if (compact) 12 else 20
    private val grid = ctx.vbox(if (compact) 12 else 18)
    private val lockPanel: View
    private val searchBox: View
    private var allApps: List<KidApp> = emptyList()
    private var query = ""

    init {
        setBackgroundColor(Palette.PAPER)
        val page = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val padH = if (compact) 20 else 36
            setPadding(ctx.dp(padH), ctx.dp(if (compact) 20 else 28), ctx.dp(padH), ctx.dp(if (compact) 14 else 20))
            // Supaya kolom cari tidak langsung fokus (keyboard tidak muncul sendiri).
            isFocusableInTouchMode = true
        }

        // Kepala: sapaan + cincin waktu
        val head = ctx.hbox(if (compact) 14 else 24).apply { gravity = Gravity.CENTER_VERTICAL }
        val hello = ctx.vbox(10)
        hello.addView(ctx.brandMark())
        hello.addView(ctx.display("Mau main\napa hari ini?", if (compact) 30f else 54f), matchWrap().apply { topMargin = ctx.dp(if (compact) 6 else 10) })
        head.addView(hello, weighted())
        val ringBox = FrameLayout(ctx)
        val ringDp = if (compact) 108 else 168
        if (compact) ring.strokePx = ctx.dpf(9f)
        ringBox.addView(ring, LayoutParams(ctx.dp(ringDp), ctx.dp(ringDp)))
        val ringText = ctx.vbox(2).apply { gravity = Gravity.CENTER }
        ringText.addView(ringNumber, matchWrap())
        ringText.addView(ringUnit, matchWrap())
        ringBox.addView(ringText, LayoutParams(ctx.dp(ringDp), ctx.dp(ringDp), Gravity.CENTER))
        head.addView(ringBox, wrap())
        page.addView(head, matchWrap())

        // Kolom cari aplikasi
        searchBox = ctx.searchField("Cari aplikasi", heightDp = if (compact) 50 else 56, textSizeSp = if (compact) 15.5f else 17f) {
            query = it
            renderGrid()
        }
        page.addView(searchBox, matchWrap().apply { topMargin = ctx.dp(if (compact) 18 else 24) })

        // Daftar aplikasi. Padding di ScrollView memotong isi, jadi kartu tidak menempel ke kolom cari/kaki.
        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            val padV = ctx.dp(if (compact) 14 else 20)
            setPadding(0, padV, 0, padV)
            clipToPadding = true
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(ctx.dp(24))
            addView(grid, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        page.addView(ctx.divider(), matchWrap().apply { height = 1; bottomMargin = ctx.dp(if (compact) 12 else 16) })

        // Kaki: tombol orang tua (tekan lama)
        val foot = ctx.hbox(12)
        foot.addView(ctx.body(if (compact) "Mode anak aktif." else "${ctx.deviceNounCap} ini sedang dalam mode anak.", 13f, Palette.FAINT), weighted())
        foot.addView(
            ctx.pill("Orang tua · tahan", Btn.OUTLINE, icon = Glyph.Kind.LOCK, heightDp = 44, textSize = 13.5f) {
                android.widget.Toast.makeText(ctx, "Tekan lama tombol ini", android.widget.Toast.LENGTH_SHORT).show()
            }.apply {
                setOnLongClickListener {
                    onParent()
                    true
                }
            },
        )
        page.addView(foot, matchWrap())
        addView(page, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // Cadangan kalau Penjaga Akses mati: tetap tahan anak saat waktu habis.
        lockPanel = ctx.lockContent(
            Glyph.Kind.CLOCK, "Sesi selesai", "Waktunya istirahat.",
            "Hebat, kamu sudah main dengan baik! Sekarang kembalikan ${ctx.deviceNoun} ke orang tua, ya.",
        ).let { content ->
            content.addView(ctx.pill("Orang tua", Btn.LIME, icon = Glyph.Kind.LOCK, heightDp = 60, textSize = 17f) { onParent() }, wrap().apply { gravity = Gravity.CENTER_HORIZONTAL })
            darkFrame(ctx, content)
        }
        lockPanel.visibility = View.GONE
        addView(lockPanel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        padForSystemBars()
    }

    fun setApps(apps: List<KidApp>) {
        allApps = apps
        searchBox.visibility = if (apps.isEmpty()) View.GONE else View.VISIBLE
        renderGrid()
    }

    /** Isi kolom cari langsung (untuk pratinjau). */
    fun setQuery(q: String) {
        (searchBox.tag as? android.widget.EditText)?.setText(q) ?: run {
            query = q.trim().lowercase()
            renderGrid()
        }
    }

    private fun renderGrid() {
        grid.removeAllViews()
        if (allApps.isEmpty()) {
            grid.addView(context.body("Belum ada aplikasi. Minta orang tua menambahkan dulu, ya.", 17f), matchWrap())
            return
        }
        val apps = if (query.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(query) }
        if (apps.isEmpty()) {
            val empty = context.vbox(8).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, context.dp(32), 0, context.dp(32))
            }
            empty.addView(context.badge(Glyph.Kind.SEARCH, Palette.SUNKEN, Palette.INK, 56, 24))
            empty.addView(context.heading("Tidak ketemu.", 20f).apply { gravity = Gravity.CENTER }, matchWrap())
            empty.addView(context.body("Coba kata lain, ya.", 15f).apply { gravity = Gravity.CENTER }, matchWrap())
            grid.addView(empty, matchWrap())
            return
        }
        val widthDp = resources.configuration.screenWidthDp - 72
        val cols = if (compact) 3 else (widthDp / 300).coerceIn(2, 5)
        apps.chunked(cols).forEachIndexed { rowIndex, rowItems ->
            // Tinggi kartu dalam satu baris disamakan (label panjang tidak bikin kartu lebih tinggi sendiri).
            val row = context.hbox(gap).apply { gravity = Gravity.TOP }
            rowItems.forEachIndexed { i, app ->
                val color = Palette.TILES[(rowIndex * cols + i) % Palette.TILES.size]
                row.addView(tile(app, color), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            }
            repeat(cols - rowItems.size) { row.addView(View(context), flex()) }
            grid.addView(row, matchWrap())
        }
    }

    private fun hideKeyboard() {
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(windowToken, 0)
        findFocus()?.clearFocus()
    }

    private fun tile(app: KidApp, color: Int): View {
        val ctx = context
        val r = ctx.dpf(if (compact) 26f else 36f)
        val t = ctx.vbox(if (compact) 10 else 16).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            if (compact) {
                setPadding(ctx.dp(8), ctx.dp(18), ctx.dp(8), ctx.dp(16))
            } else {
                setPadding(ctx.dp(14), ctx.dp(40), ctx.dp(14), ctx.dp(36))
            }
            background = ripple(rounded(color, r), r)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                hideKeyboard()
                onLaunch(app.pkg)
            }
        }
        val iconHolder = FrameLayout(ctx).apply { background = oval(Palette.SURFACE) }
        val holderDp = if (compact) 76 else 136
        val iconDp = if (compact) 52 else 92
        iconHolder.addView(ImageView(ctx).apply { setImageDrawable(app.icon) }, LayoutParams(ctx.dp(iconDp), ctx.dp(iconDp), Gravity.CENTER))
        t.addView(iconHolder, LinearLayout.LayoutParams(ctx.dp(holderDp), ctx.dp(holderDp)))
        t.addView(
            ctx.text(app.label, if (compact) 13.5f else 18f, Palette.INK, W.BOLD, -0.01f).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            },
            matchWrap(),
        )
        return t
    }

    /** Perbarui cincin waktu. */
    fun update(remainingMs: Long, totalMs: Long, timeUp: Boolean, showLockFallback: Boolean) {
        val up = timeUp || remainingMs <= 0L
        when {
            up -> { ringNumber.text = "0"; ringUnit.text = "waktu habis" }
            remainingMs >= 60_000L -> {
                ringNumber.text = "${(remainingMs + 59_999L) / 60_000L}"
                ringUnit.text = "menit lagi"
            }
            else -> {
                ringNumber.text = "${(remainingMs + 999L) / 1000L}"
                ringUnit.text = "detik lagi"
            }
        }
        ring.fraction = if (up) 0f else remainingMs.toFloat() / totalMs.coerceAtLeast(1L).toFloat()
        ring.ringColor = when {
            remainingMs <= 60_000L -> Palette.CORAL
            remainingMs <= 5 * 60_000L -> Palette.WARN
            else -> Palette.INK
        }
        lockPanel.visibility = if (up && showLockFallback) View.VISIBLE else View.GONE
    }
}

/** Isi layar gelap (blokir / waktu habis) yang dipakai bersama. */
fun Context.lockContent(icon: Glyph.Kind, eyebrowText: String, title: String, message: String): LinearLayout {
    val c = vbox(18).apply { gravity = Gravity.CENTER_HORIZONTAL }
    c.addView(badge(icon, Palette.LIME, Palette.INK, 124, 54))
    c.addView(eyebrow(eyebrowText, Palette.LIME).apply { gravity = Gravity.CENTER; textSize = 13f }, matchWrap().apply { topMargin = dp(14) })
    c.addView(display(title, 60f, Palette.WHITE).apply { gravity = Gravity.CENTER }, matchWrap())
    c.addView(body(message, 19f, Palette.WHITE_70).apply { gravity = Gravity.CENTER }, matchWrap().apply { bottomMargin = dp(14) })
    return c
}

/** Bingkai layar penuh gelap dengan isi di tengah (lebar maks 560dp). */
fun darkFrame(ctx: Context, content: View): FrameLayout {
    val frame = FrameLayout(ctx).apply {
        setBackgroundColor(Palette.INK)
        isClickable = true
    }
    val scroll = ScrollView(ctx).apply {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
    }
    val holder = FrameLayout(ctx)
    val w = minOf(ctx.dp(640), ctx.resources.displayMetrics.widthPixels - ctx.dp(48))
    holder.addView(content, FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    scroll.addView(holder, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
    frame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
    val pad = ctx.dp(24)
    frame.setPadding(pad, pad * 2, pad, pad)
    return frame
}
