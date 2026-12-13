package id.modeanak.ui

import android.content.Context
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Papan PIN dengan posisi angka diacak setiap kali tampil,
 * supaya anak tidak bisa menghafal posisi jari orang tua.
 */
class PinPadView(
    ctx: Context,
    private val onDark: Boolean,
    /** Kirim otomatis saat panjang ini tercapai; 0 = tunggu tombol ✓. */
    private val autoSubmitLength: Int,
    private val onSubmit: (PinPadView, String) -> Unit,
) : LinearLayout(ctx) {

    private val entered = StringBuilder()
    private val fg = if (onDark) Palette.WHITE else Palette.INK
    private val titleView: TextView = ctx.text("Masukkan PIN orang tua", 19f, fg, W.BOLD, -0.01f).apply { gravity = Gravity.CENTER }
    private val dots = DotsView(ctx, onDark)
    private val errorView: TextView = ctx.text(" ", 13.5f, if (onDark) 0xFFFF9C85.toInt() else Palette.DANGER, W.MED).apply { gravity = Gravity.CENTER }
    private val grid = LinearLayout(ctx).apply { orientation = VERTICAL }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(titleView, matchWrap())
        addView(dots, wrap().apply { topMargin = ctx.dp(18); gravity = Gravity.CENTER_HORIZONTAL })
        addView(errorView, matchWrap().apply { topMargin = ctx.dp(12); bottomMargin = ctx.dp(10) })
        addView(grid, wrap())
        buildKeys()
        updateDots()
    }

    fun setTitle(text: String) { titleView.text = text }

    fun showError(message: String) {
        errorView.text = message
        entered.clear()
        dots.error = true
        updateDots()
        buildKeys()
    }

    fun clear() {
        entered.clear()
        errorView.text = " "
        dots.error = false
        updateDots()
    }

    private fun buildKeys() {
        grid.removeAllViews()
        val digits = (0..9).map { it.toString() }.shuffled()
        val rows = listOf(
            listOf(digits[0], digits[1], digits[2]),
            listOf(digits[3], digits[4], digits[5]),
            listOf(digits[6], digits[7], digits[8]),
            listOf(DEL, digits[9], OK),
        )
        for (row in rows) {
            val r = LinearLayout(context).apply { orientation = HORIZONTAL }
            for (k in row) r.addView(key(k))
            grid.addView(r)
        }
    }

    private fun key(k: String): FrameLayout = context.padKey(k, onDark, 74) { press(k) }

    private fun press(k: String) {
        when (k) {
            DEL -> if (entered.isNotEmpty()) entered.deleteCharAt(entered.length - 1)
            OK -> { submit(); return }
            else -> if (entered.length < 6) entered.append(k)
        }
        errorView.text = " "
        dots.error = false
        updateDots()
        if (autoSubmitLength > 0 && entered.length == autoSubmitLength) submit()
    }

    private fun submit() {
        if (entered.length < 4) {
            errorView.text = "PIN minimal 4 angka"
            return
        }
        val pin = entered.toString()
        entered.clear()
        updateDots()
        onSubmit(this, pin)
    }

    private fun updateDots() {
        dots.count = if (autoSubmitLength > 0) autoSubmitLength else maxOf(4, minOf(6, entered.length + 1))
        dots.filled = entered.length
    }

    private companion object {
        const val DEL = PAD_DEL
        const val OK = PAD_OK
    }
}

const val PAD_DEL = "del"
const val PAD_OK = "ok"

/** Tombol bulat papan angka (papan PIN dan papan durasi). */
fun Context.padKey(k: String, onDark: Boolean, sizeDp: Int, onPress: () -> Unit): FrameLayout {
    val fg = if (onDark) Palette.WHITE else Palette.INK
    val size = dp(sizeDp)
    val mh = dp(sizeDp / 8)
    val mv = dp(sizeDp / 10)
    val box = FrameLayout(this).apply {
        layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(mh, mv, mh, mv) }
        isClickable = true
        isFocusable = true
        setOnClickListener { onPress() }
    }
    val r = size / 2f
    val glyphPx = dp((sizeDp * 0.38f).toInt())
    when (k) {
        PAD_OK -> {
            box.background = ripple(rounded(Palette.LIME, r), r)
            box.addView(ImageView(this).apply {
                setImageDrawable(Glyph(Glyph.Kind.CHECK, Palette.INK, dpf(2.6f), glyphPx))
                scaleType = ImageView.ScaleType.CENTER
            })
        }
        PAD_DEL -> {
            box.background = ripple(rounded(0, r), r, if (onDark) 0x33FFFFFF else 0x1F000000)
            box.addView(ImageView(this).apply {
                setImageDrawable(Glyph(Glyph.Kind.BACKSPACE, fg, dpf(2f), glyphPx))
                scaleType = ImageView.ScaleType.CENTER
            })
        }
        else -> {
            val bg = if (onDark) Palette.WHITE_12 else Palette.SUNKEN
            box.background = ripple(rounded(bg, r), r, if (onDark) 0x33FFFFFF else 0x1F000000)
            box.addView(
                text(k, sizeDp * 0.38f, fg, W.BOLD, 0f, 1f).apply { gravity = Gravity.CENTER },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
            )
        }
    }
    return box
}
