package id.modeanak.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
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
    private val titleView: TextView
    private val dotsView: TextView
    private val errorView: TextView
    private val grid: LinearLayout
    private val fg = if (onDark) Color.WHITE else Palette.TEXT

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        titleView = ctx.label("Masukkan PIN orang tua", 20f, fg, bold = true).apply { gravity = Gravity.CENTER }
        dotsView = ctx.label("", 30f, fg).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.3f
        }
        errorView = ctx.label("", 15f, if (onDark) 0xFFFFB4AB.toInt() else Palette.DANGER).apply { gravity = Gravity.CENTER }
        grid = LinearLayout(ctx).apply { orientation = VERTICAL }
        addView(titleView, matchWrap())
        addView(dotsView, matchWrap().apply { topMargin = ctx.dp(8) })
        addView(errorView, matchWrap().apply { topMargin = ctx.dp(4); bottomMargin = ctx.dp(8) })
        addView(grid, wrap())
        buildKeys()
        updateDots()
    }

    fun setTitle(text: String) { titleView.text = text }

    fun showError(message: String) {
        errorView.text = message
        entered.clear()
        updateDots()
        buildKeys()
    }

    fun clear() {
        entered.clear()
        errorView.text = ""
        updateDots()
    }

    private fun buildKeys() {
        grid.removeAllViews()
        val digits = (0..9).map { it.toString() }.shuffled()
        val rows = listOf(
            listOf(digits[0], digits[1], digits[2]),
            listOf(digits[3], digits[4], digits[5]),
            listOf(digits[6], digits[7], digits[8]),
            listOf("⌫", digits[9], "✓"),
        )
        for (row in rows) {
            val r = LinearLayout(context).apply { orientation = HORIZONTAL }
            for (k in row) r.addView(key(k))
            grid.addView(r)
        }
    }

    private fun key(k: String): TextView {
        val ctx = context
        val isAction = k == "⌫" || k == "✓"
        val bg = when {
            k == "✓" -> Palette.PRIMARY
            onDark -> 0x22FFFFFF
            else -> 0xFFEDF2EF.toInt()
        }
        val color = if (k == "✓") Color.WHITE else fg
        return TextView(ctx).apply {
            text = k
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isAction) 24f else 28f)
            setTextColor(color)
            typeface = Typeface.DEFAULT_BOLD
            val r = ctx.dpf(18f)
            background = ripple(rounded(bg, r), r)
            isClickable = true
            isFocusable = true
            layoutParams = LayoutParams(ctx.dp(84), ctx.dp(66)).apply { setMargins(ctx.dp(6), ctx.dp(6), ctx.dp(6), ctx.dp(6)) }
            setOnClickListener { press(k) }
        }
    }

    private fun press(k: String) {
        when (k) {
            "⌫" -> if (entered.isNotEmpty()) entered.deleteCharAt(entered.length - 1)
            "✓" -> { submit(); return }
            else -> if (entered.length < 6) entered.append(k)
        }
        errorView.text = ""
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
        val n = entered.length
        dotsView.text = if (autoSubmitLength > 0) {
            "●".repeat(n) + "○".repeat((autoSubmitLength - n).coerceAtLeast(0))
        } else {
            if (n == 0) "– – – –" else "●".repeat(n)
        }
    }
}
