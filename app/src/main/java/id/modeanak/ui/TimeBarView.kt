package id.modeanak.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.max

class TimeBarView(ctx: Context) : View(ctx) {
    var fraction: Float = 1f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    var barColor: Int = Palette.PRIMARY
        set(v) { field = v; invalidate() }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1F000000 }
    private val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val r = h / 2f
        rect.set(0f, 0f, width.toFloat(), h)
        canvas.drawRoundRect(rect, r, r, bgPaint)
        if (fraction > 0f) {
            rect.set(0f, 0f, max(h, width * fraction), h)
            fgPaint.color = barColor
            canvas.drawRoundRect(rect, r, r, fgPaint)
        }
    }
}
