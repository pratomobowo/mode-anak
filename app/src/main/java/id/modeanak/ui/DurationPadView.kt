package id.modeanak.ui

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import id.modeanak.core.DurationInput
import id.modeanak.core.SessionLimits
import id.modeanak.core.TimeText

/**
 * Papan untuk mengetik durasi sendiri, ala timer jam: angka masuk dari kanan.
 * Ketik 4-5 = 45 menit, 9-0 = 90 menit, 1-3-0 = 1 jam 30 menit.
 */
class DurationPadView(
    ctx: Context,
    private val onDark: Boolean,
    private val minMinutes: Int,
    private val maxMinutes: Int,
    private val onSubmit: (Int) -> Unit,
) : LinearLayout(ctx) {

    private val digits = StringBuilder()
    private val fg = if (onDark) Palette.WHITE else Palette.INK
    private val muted = if (onDark) Palette.WHITE_50 else Palette.MUTED
    private val faint = if (onDark) Palette.WHITE_20 else Palette.FAINT
    private val errorColor = if (onDark) 0xFFFF9C85.toInt() else Palette.DANGER
    private val readout: TextView = ctx.display("", if (ctx.isCompact) 50f else 58f, fg).apply {
        gravity = Gravity.CENTER
        isSingleLine = true
    }
    private val note: TextView = ctx.text(" ", 14f, muted, W.MED).apply { gravity = Gravity.CENTER }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(readout, matchWrap())
        addView(note, matchWrap().apply { topMargin = ctx.dp(6); bottomMargin = ctx.dp(10) })
        val grid = LinearLayout(ctx).apply { orientation = VERTICAL }
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(PAD_DEL, "0", PAD_OK),
        )
        for (row in rows) {
            val r = LinearLayout(ctx).apply { orientation = HORIZONTAL }
            for (k in row) r.addView(ctx.padKey(k, onDark, 64) { press(k) })
            grid.addView(r)
        }
        addView(grid, wrap())
        render()
    }

    /** Isi angka langsung (untuk pratinjau). */
    fun setDigits(d: String) {
        digits.clear()
        digits.append(d.filter { it.isDigit() }.trimStart('0').take(DurationInput.MAX_DIGITS))
        render()
    }

    private fun press(k: String) {
        when (k) {
            PAD_DEL -> if (digits.isNotEmpty()) digits.deleteCharAt(digits.length - 1)
            PAD_OK -> {
                submit()
                return
            }
            else -> if (!(digits.isEmpty() && k == "0") && digits.length < DurationInput.MAX_DIGITS) digits.append(k)
        }
        render()
    }

    private fun submit() {
        val total = DurationInput.minutes(digits.toString())
        val problem = if (digits.isEmpty()) "Ketik durasinya dulu" else DurationInput.problem(total, minMinutes, maxMinutes)
        if (problem != null) {
            note.text = problem
            note.setTextColor(errorColor)
            return
        }
        onSubmit(total)
    }

    private fun render() {
        val typed = digits.toString()
        val (h, m) = DurationInput.parts(typed)
        val color = if (typed.isEmpty()) faint else fg
        val sb = SpannableStringBuilder()
        fun num(t: String) {
            val start = sb.length
            sb.append(t)
            sb.setSpan(ForegroundColorSpan(color), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        fun gap(scale: Float) {
            val start = sb.length
            sb.append(" ")
            sb.setSpan(RelativeSizeSpan(scale), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        fun unit(t: String) {
            val start = sb.length
            sb.append(t)
            sb.setSpan(RelativeSizeSpan(0.36f), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(muted), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        num("$h")
        gap(0.8f)
        unit("jam")
        gap(1.4f)
        num(m.toString().padStart(2, '0'))
        gap(0.8f)
        unit("menit")
        readout.text = sb

        val total = DurationInput.minutes(typed)
        note.setTextColor(muted)
        note.text = when {
            typed.isEmpty() -> "Ketik jam lalu menit. Contoh: 1-3-0 = 1 jam 30 menit."
            else -> DurationInput.problem(total, minMinutes, maxMinutes)?.also { note.setTextColor(errorColor) }
                ?: "Total ${TimeText.minutesLabel(total)}"
        }
    }
}

/** Sheet untuk mengetik durasi (dipakai beranda orang tua dan menu "Atur sesi"). */
fun Context.durationSheet(
    eyebrowText: String,
    title: String,
    maxMinutes: Int,
    initialDigits: String = "",
    onDone: (Int) -> Unit,
): Sheet {
    val sheet = Sheet(this).eyebrow(eyebrowText).title(title)
    val pad = DurationPadView(this, onDark = false, SessionLimits.MIN_MINUTES, maxMinutes) { m ->
        sheet.dismiss()
        onDone(m)
    }
    if (initialDigits.isNotEmpty()) pad.setDigits(initialDigits)
    return sheet.content(pad).action("Batal", Btn.TEXT)
}
