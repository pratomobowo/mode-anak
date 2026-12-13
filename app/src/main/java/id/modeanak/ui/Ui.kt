package id.modeanak.ui

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Warna dan komponen tampilan sederhana (tanpa library tambahan). */
object Palette {
    const val PRIMARY = 0xFF2E7D5B.toInt()
    const val PRIMARY_DARK = 0xFF1F5A41.toInt()
    const val PRIMARY_SOFT = 0xFFE3F1EA.toInt()
    const val BG = 0xFFF5F7F6.toInt()
    const val CARD = 0xFFFFFFFF.toInt()
    const val TEXT = 0xFF1B2420.toInt()
    const val MUTED = 0xFF5D6B64.toInt()
    const val LINE = 0xFFDCE3DF.toInt()
    const val DANGER = 0xFFC62828.toInt()
    const val DANGER_SOFT = 0xFFFDECEA.toInt()
    const val WARN = 0xFFB26A00.toInt()
    const val DARK_BG = 0xFF14211B.toInt()
    const val KID_BG = 0xFFEAF5EF.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

fun rounded(color: Int, radius: Float, strokeColor: Int = 0, strokeWidth: Int = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(color)
        if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
    }

fun ripple(content: GradientDrawable, radius: Float): RippleDrawable =
    RippleDrawable(ColorStateList.valueOf(0x22000000), content, rounded(Color.BLACK, radius))

fun spacer(px: Int): GradientDrawable = GradientDrawable().apply {
    setSize(px, px)
    setColor(Color.TRANSPARENT)
}

fun Context.label(
    text: CharSequence,
    sizeSp: Float = 16f,
    color: Int = Palette.TEXT,
    bold: Boolean = false,
): TextView = TextView(this).apply {
    this.text = text
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
    setLineSpacing(0f, 1.15f)
}

enum class BtnStyle { PRIMARY, SECONDARY, DANGER, GHOST, ON_DARK }

fun Context.button(text: CharSequence, style: BtnStyle = BtnStyle.PRIMARY, onClick: (View) -> Unit): Button =
    Button(this).apply {
        this.text = text
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        stateListAnimator = null
        minHeight = dp(48)
        minimumHeight = dp(48)
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(20), dp(10), dp(20), dp(10))
        val bg: Int
        val fg: Int
        var stroke = 0
        when (style) {
            BtnStyle.PRIMARY -> { bg = Palette.PRIMARY; fg = Color.WHITE }
            BtnStyle.SECONDARY -> { bg = Palette.PRIMARY_SOFT; fg = Palette.PRIMARY_DARK }
            BtnStyle.DANGER -> { bg = Palette.DANGER_SOFT; fg = Palette.DANGER }
            BtnStyle.GHOST -> { bg = Color.TRANSPARENT; fg = Palette.PRIMARY_DARK; stroke = Palette.LINE }
            BtnStyle.ON_DARK -> { bg = 0x26FFFFFF; fg = Color.WHITE; stroke = 0x55FFFFFF }
        }
        setTextColor(fg)
        val r = dpf(14f)
        background = ripple(rounded(bg, r, stroke, if (stroke != 0) dp(1) else 0), r)
        setOnClickListener(onClick)
    }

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
    if (spacingDp > 0) {
        dividerDrawable = spacer(dp(spacingDp))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
    }
}

fun Context.card(spacingDp: Int = 10): LinearLayout = vbox(spacingDp).apply {
    background = rounded(Palette.CARD, dpf(20f), Palette.LINE, dp(1))
    setPadding(dp(20), dp(18), dp(20), dp(18))
}

fun matchWrap(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

fun wrap(): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

fun weighted(w: Float = 1f): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w)

/** Android 15+ menggambar sampai ke tepi layar; beri jarak supaya tidak tertutup status bar/navigasi. */
@Suppress("DEPRECATION")
fun View.padForSystemBars(extraDp: Int = 0) {
    val extra = context.dp(extraDp)
    setOnApplyWindowInsetsListener { v, insets ->
        if (Build.VERSION.SDK_INT >= 30) {
            val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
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

/** Halaman bergulir dengan kolom di tengah. Mengembalikan kolom untuk diisi. */
fun Activity.scrollPage(maxWidthDp: Int = 720, bg: Int = Palette.BG): LinearLayout {
    val column = MaxWidthColumn(this, dp(maxWidthDp)).apply {
        orientation = LinearLayout.VERTICAL
        dividerDrawable = spacer(dp(16))
        showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        setPadding(dp(20), dp(20), dp(20), dp(32))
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
        addView(holder, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
    scroll.padForSystemBars()
    setContentView(scroll)
    return column
}

/** Judul halaman dengan tombol kembali. */
fun Activity.pageHeader(title: String, subtitle: String? = null, back: Boolean = true): View {
    val box = vbox(4)
    if (back) {
        box.addView(
            button("← Kembali", BtnStyle.GHOST) { finish() }.apply { setPadding(dp(14), dp(6), dp(14), dp(6)) },
            wrap(),
        )
    }
    box.addView(label(title, 26f, Palette.TEXT, bold = true))
    if (subtitle != null) box.addView(label(subtitle, 15f, Palette.MUTED))
    return box
}
