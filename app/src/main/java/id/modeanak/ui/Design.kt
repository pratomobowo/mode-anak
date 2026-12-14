package id.modeanak.ui

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import id.modeanak.R

/*
 * Design system Mode Anak.
 * Gaya: kertas hangat + tinta pekat + aksen lime, tipografi Plus Jakarta Sans, bentuk pil dan kartu bulat.
 */

object Palette {
    const val PAPER = 0xFFF4F2EE.toInt()
    const val SURFACE = 0xFFFFFFFF.toInt()
    const val SUNKEN = 0xFFEDEAE4.toInt()
    const val INK = 0xFF111113.toInt()
    const val INK_2 = 0xFF1D1D22.toInt()
    const val MUTED = 0xFF6E6C72.toInt()
    const val FAINT = 0xFFA3A0A6.toInt()
    const val LINE = 0xFFE5E1D8.toInt()
    const val LIME = 0xFFD7FF3A.toInt()
    const val LIME_SOFT = 0xFFF1FFC2.toInt()
    const val LIME_DEEP = 0xFF5B7A00.toInt()
    const val VIOLET = 0xFF6C4DF6.toInt()
    const val CORAL = 0xFFFF6B4A.toInt()
    const val CORAL_SOFT = 0xFFFFE8E1.toInt()
    const val DANGER = 0xFFD93036.toInt()
    const val DANGER_SOFT = 0xFFFDECEC.toInt()
    const val WARN = 0xFFF5A524.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val WHITE_70 = 0xB3FFFFFF.toInt()
    const val WHITE_50 = 0x80FFFFFF.toInt()
    const val WHITE_12 = 0x1FFFFFFF
    const val WHITE_20 = 0x33FFFFFF

    /** Warna kartu aplikasi di beranda anak (pastel bergiliran). */
    val TILES = intArrayOf(
        0xFFEAF9C6.toInt(), 0xFFE6E0FF.toInt(), 0xFFFFE3D9.toInt(), 0xFFDDF1FF.toInt(), 0xFFFFF1C7.toInt(),
    )
}

enum class W(val res: Int) {
    REG(R.font.jakarta_regular),
    MED(R.font.jakarta_medium),
    SEMI(R.font.jakarta_semibold),
    BOLD(R.font.jakarta_bold),
    XBOLD(R.font.jakarta_extrabold),
}

object Fonts {
    private val cache = HashMap<W, Typeface>()
    fun get(ctx: Context, w: W): Typeface = cache.getOrPut(w) {
        try { ctx.resources.getFont(w.res) } catch (e: Exception) { Typeface.DEFAULT }
    }
}

// ---------- Ukuran ----------

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density
val Context.isWide: Boolean get() = resources.configuration.screenWidthDp >= 900
/** Lebar HP (potret): tata letak dirapatkan, tombol pindah ke bawah teks. */
val Context.isCompact: Boolean get() = resources.configuration.screenWidthDp < 600
/** "tablet" atau "HP", sesuai ukuran perangkat. */
val Context.deviceNoun: String get() = if (resources.configuration.smallestScreenWidthDp >= 600) "tablet" else "HP"
val Context.deviceNounCap: String get() = deviceNoun.replaceFirstChar { it.uppercase() }

// ---------- Bentuk ----------

fun rounded(color: Int, radius: Float, strokeColor: Int = 0, strokeWidth: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(color)
        if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
    }

fun oval(color: Int, strokeColor: Int = 0, strokeWidth: Int = 0): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
    if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
}

fun ripple(content: GradientDrawable, radius: Float, rippleColor: Int = 0x1F000000): RippleDrawable =
    RippleDrawable(ColorStateList.valueOf(rippleColor), content, rounded(Color.BLACK, radius))

fun spacer(px: Int): GradientDrawable = GradientDrawable().apply {
    setSize(px, px)
    setColor(Color.TRANSPARENT)
}

// ---------- Teks ----------

fun Context.text(
    t: CharSequence,
    size: Float = 15f,
    color: Int = Palette.INK,
    w: W = W.MED,
    spacing: Float = 0f,
    lineMult: Float = 1.25f,
): TextView = TextView(this).apply {
    text = t
    setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
    setTextColor(color)
    typeface = Fonts.get(this@text, w)
    letterSpacing = spacing
    setLineSpacing(0f, lineMult)
    includeFontPadding = false
}

fun Context.display(t: CharSequence, size: Float = 40f, color: Int = Palette.INK): TextView =
    text(t, size, color, W.XBOLD, -0.035f, 1.02f)

fun Context.heading(t: CharSequence, size: Float = 20f, color: Int = Palette.INK): TextView =
    text(t, size, color, W.BOLD, -0.015f, 1.15f)

fun Context.body(t: CharSequence, size: Float = 14.5f, color: Int = Palette.MUTED): TextView =
    text(t, size, color, W.REG, 0f, 1.4f)

fun Context.eyebrow(t: String, color: Int = Palette.MUTED): TextView =
    text(t.uppercase(), 11.5f, color, W.BOLD, 0.14f, 1.1f)

// ---------- Tombol ----------

enum class Btn { INK, LIME, OUTLINE, SOFT, DANGER, ON_DARK, TEXT, TEXT_ON_DARK }

fun Context.pill(
    label: CharSequence,
    style: Btn = Btn.INK,
    icon: Glyph.Kind? = null,
    trailing: Glyph.Kind? = null,
    heightDp: Int = 52,
    textSize: Float = 15.5f,
    onClick: (View) -> Unit,
): TextView {
    val (bg, fg, stroke) = when (style) {
        Btn.INK -> Triple(Palette.INK, Palette.WHITE, 0)
        Btn.LIME -> Triple(Palette.LIME, Palette.INK, 0)
        Btn.OUTLINE -> Triple(Color.TRANSPARENT, Palette.INK, 0x33111113)
        Btn.SOFT -> Triple(Palette.SURFACE, Palette.INK, Palette.LINE)
        Btn.DANGER -> Triple(Palette.DANGER_SOFT, Palette.DANGER, 0)
        Btn.ON_DARK -> Triple(Palette.WHITE_12, Palette.WHITE, Palette.WHITE_20)
        Btn.TEXT -> Triple(Color.TRANSPARENT, Palette.INK, 0)
        Btn.TEXT_ON_DARK -> Triple(Color.TRANSPARENT, Palette.WHITE_70, 0)
    }
    return text(label, textSize, fg, W.SEMI, -0.005f, 1.1f).apply {
        gravity = Gravity.CENTER
        isSingleLine = true
        ellipsize = TextUtils.TruncateAt.END
        minHeight = dp(heightDp)
        val padH = if (style == Btn.TEXT || style == Btn.TEXT_ON_DARK) 12 else 22
        setPadding(dp(padH), dp(6), dp(padH), dp(6))
        val r = dpf(heightDp / 2f)
        val rippleColor = if (style == Btn.INK || style == Btn.ON_DARK || style == Btn.TEXT_ON_DARK) 0x33FFFFFF else 0x1F000000
        background = ripple(rounded(bg, r, stroke, if (stroke != 0) dp(1) + 1 else 0), r, rippleColor)
        isClickable = true
        isFocusable = true
        val g = dp(18)
        setCompoundDrawablesRelative(
            icon?.let { Glyph(it, fg, dpf(2f), g) }, null,
            trailing?.let { Glyph(it, fg, dpf(2f), g) }, null,
        )
        compoundDrawablePadding = dp(10)
        setOnClickListener(onClick)
    }
}

/** Tombol bulat berisi ikon saja. */
fun Context.circleButton(kind: Glyph.Kind, style: Btn = Btn.OUTLINE, sizeDp: Int = 48, onClick: (View) -> Unit): ImageView {
    val (bg, fg, stroke) = when (style) {
        Btn.INK -> Triple(Palette.INK, Palette.WHITE, 0)
        Btn.LIME -> Triple(Palette.LIME, Palette.INK, 0)
        Btn.ON_DARK -> Triple(Palette.WHITE_12, Palette.WHITE, Palette.WHITE_20)
        Btn.SOFT -> Triple(Palette.SURFACE, Palette.INK, Palette.LINE)
        else -> Triple(Color.TRANSPARENT, Palette.INK, 0x33111113)
    }
    return ImageView(this).apply {
        val r = dpf(sizeDp / 2f)
        background = ripple(rounded(bg, r, stroke, if (stroke != 0) dp(1) + 1 else 0), r)
        val g = (sizeDp * 0.42f).toInt()
        setImageDrawable(Glyph(kind, fg, dpf(2.2f), dp(g)))
        scaleType = ImageView.ScaleType.CENTER
        isClickable = true
        isFocusable = true
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        setOnClickListener(onClick)
    }
}

// ---------- Komponen ----------

fun Context.vbox(spacingDp: Int = 12): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    if (spacingDp > 0) {
        dividerDrawable = spacer(dp(spacingDp))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
}

fun Context.hbox(spacingDp: Int = 12): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    isBaselineAligned = false
    if (spacingDp > 0) {
        dividerDrawable = spacer(dp(spacingDp))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
}

/** Kartu putih. */
fun Context.surface(spacingDp: Int = 14, padDp: Int = 22, radiusDp: Float = 28f): LinearLayout = vbox(spacingDp).apply {
    background = rounded(Palette.SURFACE, dpf(radiusDp), Palette.LINE, dp(1))
    setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp))
}

/** Panel gelap (tinta). */
fun Context.inkPanel(spacingDp: Int = 16, padDp: Int = 28, radiusDp: Float = 32f): LinearLayout = vbox(spacingDp).apply {
    background = rounded(Palette.INK, dpf(radiusDp))
    setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp))
}

/** Label kecil berbentuk pil. */
fun Context.tag(t: String, bg: Int, fg: Int, icon: Glyph.Kind? = null): TextView =
    text(t, 12f, fg, W.SEMI, 0.01f, 1.1f).apply {
        isSingleLine = true
        background = rounded(bg, dpf(999f))
        setPadding(dp(10), dp(5), dp(10), dp(5))
        gravity = Gravity.CENTER_VERTICAL
        if (icon != null) {
            setCompoundDrawablesRelative(Glyph(icon, fg, dpf(1.8f), dp(13)), null, null, null)
            compoundDrawablePadding = dp(5)
        }
    }

/** Ikon dalam lingkaran. */
fun Context.badge(kind: Glyph.Kind, bg: Int, fg: Int, sizeDp: Int = 42, glyphDp: Int = 20): ImageView =
    ImageView(this).apply {
        background = oval(bg)
        setImageDrawable(Glyph(kind, fg, dpf(2f), dp(glyphDp)))
        scaleType = ImageView.ScaleType.CENTER
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

fun Context.divider(color: Int = Palette.LINE): View = View(this).apply {
    setBackgroundColor(color)
    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
}

/**
 * Judul + tag dalam satu baris. Kalau sempit, judul yang dipotong "…"; tag tidak pernah terlipat.
 * Tambahkan hasilnya dengan lebar WRAP_CONTENT (mis. `wrap()`), bukan MATCH_PARENT.
 */
fun Context.titleWithTag(title: TextView, tag: View?): View {
    if (tag == null) return title.singleLineEllipsis()
    val row = hbox(8)
    row.addView(title.singleLineEllipsis(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    row.addView(tag, wrap())
    return row
}

fun TextView.singleLineEllipsis(): TextView = apply {
    maxLines = 1
    ellipsize = TextUtils.TruncateAt.END
}

fun matchWrap(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

fun wrap(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

fun weighted(w: Float = 1f): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w)

/** Pengisi ruang kosong di baris (tinggi 1px supaya tidak ikut memanjang). */
fun flex(w: Float = 1f): LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, 1, w)

// ---------- Tata letak halaman ----------

/** Android 15+ menggambar sampai ke tepi layar; beri jarak supaya tidak tertutup status bar/navigasi. */
@Suppress("DEPRECATION")
fun View.padForSystemBars(extraDp: Int = 0) {
    val extra = context.dp(extraDp)
    setOnApplyWindowInsetsListener { v, insets ->
        if (Build.VERSION.SDK_INT >= 30) {
            val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
            v.setPadding(i.left + extra, i.top + extra, i.right + extra, i.bottom + extra)
        } else {
            v.setPadding(
                insets.systemWindowInsetLeft + extra, insets.systemWindowInsetTop + extra,
                insets.systemWindowInsetRight + extra, insets.systemWindowInsetBottom + extra,
            )
        }
        insets
    }
    requestApplyInsets()
}

/** Kolom dengan lebar maksimum, supaya rapi di layar tablet yang lebar. */
class MaxWidthColumn(ctx: Context, private val maxWidthPx: Int) : LinearLayout(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val spec = if (w > maxWidthPx) MeasureSpec.makeMeasureSpec(maxWidthPx, MeasureSpec.EXACTLY) else widthMeasureSpec
        super.onMeasure(spec, heightMeasureSpec)
    }
}

class Page(val root: View, val column: LinearLayout)

/** Halaman bergulir dengan kolom di tengah. */
fun Context.page(maxWidthDp: Int = 760, bg: Int = Palette.PAPER, spacingDp: Int = 20): Page {
    val column = MaxWidthColumn(this, dp(maxWidthDp)).apply {
        orientation = LinearLayout.VERTICAL
        dividerDrawable = spacer(dp(spacingDp))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        setPadding(dp(24), dp(24), dp(24), dp(40))
    }
    val holder = FrameLayout(this).apply {
        addView(
            column,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL),
        )
    }
    val scroll = ScrollView(this).apply {
        setBackgroundColor(bg)
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        addView(holder, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
    scroll.padForSystemBars()
    return Page(scroll, column)
}

fun Activity.setPage(p: Page) = setContentView(p.root)

/** Merek kecil: lencana perisai + "mode anak." */
fun Context.brandMark(onDark: Boolean = false): View {
    val row = hbox(10)
    row.addView(badge(Glyph.Kind.SHIELD_SMILE, Palette.LIME, Palette.INK, 36, 20))
    val word = text("mode anak", 19f, if (onDark) Palette.WHITE else Palette.INK, W.XBOLD, -0.03f, 1f)
    val dot = text(".", 19f, if (onDark) Palette.LIME else Palette.LIME_DEEP, W.XBOLD, 0f, 1f)
    val wordRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    wordRow.addView(word)
    wordRow.addView(dot)
    row.addView(wordRow)
    return row
}

/** Kepala halaman turunan: tombol kembali, eyebrow, judul besar. */
fun Context.subpageHeader(eyebrowText: String, title: String, subtitle: String?, onBack: () -> Unit): View {
    val box = vbox(14)
    box.addView(circleButton(Glyph.Kind.ARROW_LEFT, Btn.SOFT, 44) { onBack() })
    val texts = vbox(8)
    texts.addView(eyebrow(eyebrowText))
    texts.addView(display(title, 34f))
    if (subtitle != null) texts.addView(body(subtitle, 15f))
    box.addView(texts, matchWrap())
    return box
}

/** Baris pengaturan: ikon, judul, deskripsi, lalu elemen di kanan. */
fun Context.settingRow(icon: Glyph.Kind, title: String, desc: String?, trailing: View?, iconBg: Int = Palette.SUNKEN): LinearLayout {
    val row = hbox(14).apply { gravity = Gravity.CENTER_VERTICAL }
    row.addView(badge(icon, iconBg, Palette.INK, 42, 20))
    val texts = vbox(3)
    texts.addView(text(title, 15.5f, Palette.INK, W.SEMI))
    if (desc != null) texts.addView(body(desc, 13f))
    row.addView(texts, weighted())
    if (trailing != null) row.addView(trailing, wrap())
    return row
}

/** Kartu pilihan (radio): judul, tag opsional, keterangan, dan titik centang. */
fun Context.choiceCard(title: String, tag: View?, detail: String, selected: Boolean, onClick: () -> Unit): View {
    val r = dpf(20f)
    val card = hbox(14).apply {
        background = ripple(
            rounded(if (selected) Palette.PAPER else Palette.SURFACE, r, if (selected) Palette.INK else Palette.LINE, if (selected) dp(2) else dp(1)),
            r,
        )
        setPadding(dp(18), dp(16), dp(18), dp(16))
        isClickable = true
        setOnClickListener { onClick() }
    }
    val texts = vbox(4)
    texts.addView(titleWithTag(text(title, 15f, Palette.INK, W.BOLD), tag), wrap())
    texts.addView(body(detail, 13f), matchWrap())
    card.addView(texts, weighted())
    card.addView(checkDot(selected), LinearLayout.LayoutParams(dp(26), dp(26)))
    return card
}

/** Deretan tag yang otomatis turun ke baris berikutnya kalau penuh. */
class FlowLayout(ctx: Context, private val hGap: Int, private val vGap: Int) : ViewGroup(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val unbounded = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
        val maxW = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var x = 0
        var y = 0
        var rowH = 0
        var widest = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (c.visibility == GONE) continue
            c.measure(
                if (unbounded) MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED) else MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            if (!unbounded && x > 0 && x + c.measuredWidth > maxW) {
                x = 0
                y += rowH + vGap
                rowH = 0
            }
            x += c.measuredWidth + hGap
            widest = maxOf(widest, x - hGap)
            rowH = maxOf(rowH, c.measuredHeight)
        }
        setMeasuredDimension(
            resolveSize(widest + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(y + rowH + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l - paddingLeft - paddingRight
        var x = 0
        var y = 0
        var rowH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (c.visibility == GONE) continue
            if (x > 0 && x + c.measuredWidth > maxW) {
                x = 0
                y += rowH + vGap
                rowH = 0
            }
            c.layout(paddingLeft + x, paddingTop + y, paddingLeft + x + c.measuredWidth, paddingTop + y + c.measuredHeight)
            x += c.measuredWidth + hGap
            rowH = maxOf(rowH, c.measuredHeight)
        }
    }
}

/**
 * Kolom cari berbentuk pil dengan tombol hapus. [onChange] menerima teks yang sudah di-trim dan huruf kecil.
 */
fun Context.searchField(hint: String, heightDp: Int = 54, textSizeSp: Float = 15.5f, onChange: (String) -> Unit): LinearLayout {
    val box = hbox(10).apply {
        background = rounded(Palette.SURFACE, dpf(999f), Palette.LINE, dp(1))
        setPadding(dp(18), 0, dp(8), 0)
        minimumHeight = dp(heightDp)
    }
    box.addView(ImageView(this).apply { setImageDrawable(Glyph(Glyph.Kind.SEARCH, Palette.MUTED, dpf(2f), dp(20))) })
    val input = android.widget.EditText(this).apply {
        this.hint = hint
        setHintTextColor(Palette.FAINT)
        setTextColor(Palette.INK)
        textSize = textSizeSp
        typeface = Fonts.get(this@searchField, W.MED)
        setSingleLine()
        imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
        background = null
        setPadding(0, dp(12), 0, dp(12))
    }
    box.addView(input, weighted())
    val clear = ImageView(this).apply {
        val r = dpf(19f)
        background = ripple(rounded(Palette.SUNKEN, r), r)
        setImageDrawable(Glyph(Glyph.Kind.CLOSE, Palette.INK, dpf(2f), dp(16)))
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = "Hapus pencarian"
        visibility = View.GONE
        setOnClickListener { input.setText("") }
    }
    box.addView(clear, LinearLayout.LayoutParams(dp(38), dp(38)))
    input.addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        override fun afterTextChanged(s: android.text.Editable?) {
            clear.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            onChange(s?.toString()?.trim()?.lowercase() ?: "")
        }
    })
    box.tag = input
    input.setOnEditorActionListener { v, _, _ ->
        v.clearFocus()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
            .hideSoftInputFromWindow(v.windowToken, 0)
        true
    }
    return box
}
