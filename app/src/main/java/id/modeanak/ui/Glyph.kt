package id.modeanak.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import kotlin.math.min

/**
 * Ikon garis buatan sendiri (grid 24×24), jadi tidak perlu library ikon.
 * Ketebalan garis tetap dalam piksel layar, berapa pun ukuran ikonnya.
 */
class Glyph(
    private val kind: Kind,
    private val color: Int,
    private val strokePx: Float,
    private val sizePx: Int,
    /** Warna detail (mata dan senyum pada logo perisai). */
    private val accent: Int = Palette.LIME,
) : Drawable() {

    enum class Kind {
        CHECK, ARROW_RIGHT, ARROW_LEFT, PLUS, MINUS, APPS, SLIDERS, CLOCK, LOCK, SHIELD, SHIELD_SMILE,
        HOME, BACK, SPARK, FILTER, MOON, PLAY, BELL, USER, SEARCH, DEVICE, BOLT, TRASH, BACKSPACE, CHART, EDIT, CLOSE,
    }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = this@Glyph.color
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = this@Glyph.color
    }
    private val path = Path()
    private val oval = RectF()

    init {
        setBounds(0, 0, sizePx, sizePx)
    }

    override fun getIntrinsicWidth() = sizePx
    override fun getIntrinsicHeight() = sizePx

    override fun draw(c: Canvas) {
        val b = bounds
        val size = min(b.width(), b.height()).toFloat()
        val s = size / 24f
        c.save()
        c.translate(b.left + (b.width() - size) / 2f, b.top + (b.height() - size) / 2f)
        c.scale(s, s)
        stroke.strokeWidth = strokePx / s
        when (kind) {
            Kind.CHECK -> line(c, 5f, 12.5f, 10f, 17.5f, 19.5f, 7f)
            Kind.ARROW_RIGHT -> {
                line(c, 4.5f, 12f, 19.5f, 12f)
                line(c, 13f, 5.5f, 19.5f, 12f, 13f, 18.5f)
            }
            Kind.ARROW_LEFT -> {
                line(c, 19.5f, 12f, 4.5f, 12f)
                line(c, 11f, 5.5f, 4.5f, 12f, 11f, 18.5f)
            }
            Kind.PLUS -> {
                line(c, 12f, 5f, 12f, 19f)
                line(c, 5f, 12f, 19f, 12f)
            }
            Kind.MINUS -> line(c, 5f, 12f, 19f, 12f)
            Kind.APPS -> {
                rr(c, 4f, 4f, 10.5f, 10.5f, 2.5f)
                rr(c, 13.5f, 4f, 20f, 10.5f, 2.5f)
                rr(c, 4f, 13.5f, 10.5f, 20f, 2.5f)
                rr(c, 13.5f, 13.5f, 20f, 20f, 2.5f)
            }
            Kind.SLIDERS -> {
                line(c, 4f, 8f, 6.5f, 8f); line(c, 11.5f, 8f, 20f, 8f)
                c.drawCircle(9f, 8f, 2.5f, stroke)
                line(c, 4f, 16f, 12.5f, 16f); line(c, 17.5f, 16f, 20f, 16f)
                c.drawCircle(15f, 16f, 2.5f, stroke)
            }
            Kind.CLOCK -> {
                c.drawCircle(12f, 12f, 8.5f, stroke)
                line(c, 12f, 7.5f, 12f, 12f, 15.5f, 14f)
            }
            Kind.LOCK -> {
                rr(c, 5f, 10.5f, 19f, 20.5f, 3f)
                path.reset()
                path.moveTo(8f, 10.5f)
                path.lineTo(8f, 8f)
                oval.set(8f, 4f, 16f, 12f)
                path.arcTo(oval, 180f, 180f)
                path.lineTo(16f, 10.5f)
                c.drawPath(path, stroke)
                c.drawCircle(12f, 15.5f, 1.5f, fill)
            }
            Kind.SHIELD -> c.drawPath(shield(), stroke)
            Kind.SHIELD_SMILE -> {
                c.drawPath(shield(), fill)
                val old = stroke.color
                fill.color = accent
                stroke.color = accent
                c.drawCircle(9.6f, 10.2f, 1.25f, fill)
                c.drawCircle(14.4f, 10.2f, 1.25f, fill)
                path.reset()
                path.moveTo(9f, 13.6f)
                path.quadTo(12f, 16.6f, 15f, 13.6f)
                c.drawPath(path, stroke)
                fill.color = color
                stroke.color = old
            }
            Kind.HOME -> {
                line(c, 4f, 11.5f, 12f, 4.5f, 20f, 11.5f)
                path.reset()
                path.moveTo(6.5f, 10f); path.lineTo(6.5f, 18f)
                path.quadTo(6.5f, 20f, 8.5f, 20f); path.lineTo(15.5f, 20f)
                path.quadTo(17.5f, 20f, 17.5f, 18f); path.lineTo(17.5f, 10f)
                c.drawPath(path, stroke)
            }
            Kind.BACK -> {
                line(c, 9f, 6f, 4.5f, 10.5f, 9f, 15f)
                path.reset()
                path.moveTo(4.5f, 10.5f); path.lineTo(14.5f, 10.5f)
                path.cubicTo(17.5f, 10.5f, 19.5f, 12.5f, 19.5f, 15.25f)
                path.cubicTo(19.5f, 18f, 17.5f, 20f, 14.5f, 20f)
                path.lineTo(11f, 20f)
                c.drawPath(path, stroke)
            }
            Kind.SPARK -> {
                path.reset()
                path.moveTo(12f, 3f)
                path.cubicTo(12.6f, 8.4f, 15.6f, 11.4f, 21f, 12f)
                path.cubicTo(15.6f, 12.6f, 12.6f, 15.6f, 12f, 21f)
                path.cubicTo(11.4f, 15.6f, 8.4f, 12.6f, 3f, 12f)
                path.cubicTo(8.4f, 11.4f, 11.4f, 8.4f, 12f, 3f)
                path.close()
                c.drawPath(path, fill)
            }
            Kind.FILTER -> {
                path.reset()
                path.moveTo(4f, 5f); path.lineTo(20f, 5f); path.lineTo(14f, 12.5f)
                path.lineTo(14f, 19f); path.lineTo(10f, 17f); path.lineTo(10f, 12.5f); path.close()
                c.drawPath(path, stroke)
            }
            Kind.MOON -> {
                path.reset()
                path.moveTo(19.5f, 14.5f)
                path.cubicTo(18.4f, 17.7f, 15.4f, 20f, 11.8f, 20f)
                path.cubicTo(7.3f, 20f, 3.8f, 16.4f, 3.8f, 12f)
                path.cubicTo(3.8f, 8.4f, 6.1f, 5.4f, 9.3f, 4.3f)
                path.cubicTo(8.9f, 5.2f, 8.7f, 6.2f, 8.7f, 7.3f)
                path.cubicTo(8.7f, 11.6f, 12.2f, 15.1f, 16.5f, 15.1f)
                path.cubicTo(17.6f, 15.1f, 18.6f, 14.9f, 19.5f, 14.5f)
                path.close()
                c.drawPath(path, stroke)
            }
            Kind.PLAY -> {
                rr(c, 3.5f, 5f, 20.5f, 19f, 4f)
                path.reset()
                path.moveTo(10.2f, 9.2f); path.lineTo(15f, 12f); path.lineTo(10.2f, 14.8f); path.close()
                c.drawPath(path, fill)
                c.drawPath(path, stroke)
            }
            Kind.BELL -> {
                path.reset()
                path.moveTo(6f, 16.5f); path.lineTo(6f, 11f)
                path.cubicTo(6f, 7.7f, 8.7f, 5f, 12f, 5f)
                path.cubicTo(15.3f, 5f, 18f, 7.7f, 18f, 11f)
                path.lineTo(18f, 16.5f); path.lineTo(19.5f, 18f); path.lineTo(4.5f, 18f); path.close()
                c.drawPath(path, stroke)
                line(c, 10.5f, 20.8f, 13.5f, 20.8f)
            }
            Kind.USER -> {
                c.drawCircle(12f, 8.5f, 3.8f, stroke)
                path.reset()
                oval.set(5f, 14f, 19f, 28f)
                path.arcTo(oval, 180f, 180f, true)
                c.drawPath(path, stroke)
            }
            Kind.SEARCH -> {
                c.drawCircle(11f, 11f, 6.5f, stroke)
                line(c, 16f, 16f, 20f, 20f)
            }
            Kind.DEVICE -> {
                rr(c, 6.5f, 3f, 17.5f, 21f, 2.5f)
                line(c, 10.5f, 17.8f, 13.5f, 17.8f)
            }
            Kind.BOLT -> {
                path.reset()
                path.moveTo(13f, 3f); path.lineTo(5f, 13.5f); path.lineTo(11.5f, 13.5f)
                path.lineTo(10.5f, 21f); path.lineTo(19f, 10.5f); path.lineTo(12.5f, 10.5f); path.close()
                c.drawPath(path, stroke)
            }
            Kind.TRASH -> {
                line(c, 4.5f, 6.5f, 19.5f, 6.5f)
                line(c, 9f, 6.5f, 9f, 4.5f, 15f, 4.5f, 15f, 6.5f)
                path.reset()
                path.moveTo(6.5f, 6.5f); path.lineTo(7.5f, 19f)
                path.quadTo(7.6f, 20.5f, 9f, 20.5f); path.lineTo(15f, 20.5f)
                path.quadTo(16.4f, 20.5f, 16.5f, 19f); path.lineTo(17.5f, 6.5f)
                c.drawPath(path, stroke)
            }
            Kind.CLOSE -> {
                line(c, 6.5f, 6.5f, 17.5f, 17.5f)
                line(c, 17.5f, 6.5f, 6.5f, 17.5f)
            }
            Kind.EDIT -> {
                path.reset()
                path.moveTo(4.5f, 19.5f); path.lineTo(5.2f, 15.6f)
                path.lineTo(15.6f, 5.2f); path.lineTo(18.8f, 8.4f)
                path.lineTo(8.4f, 18.8f); path.close()
                c.drawPath(path, stroke)
                line(c, 13.4f, 7.4f, 16.6f, 10.6f)
            }
            Kind.BACKSPACE -> {
                path.reset()
                path.moveTo(9f, 5.5f); path.lineTo(19f, 5.5f)
                path.quadTo(21f, 5.5f, 21f, 7.5f); path.lineTo(21f, 16.5f)
                path.quadTo(21f, 18.5f, 19f, 18.5f); path.lineTo(9f, 18.5f)
                path.lineTo(3f, 12f); path.close()
                c.drawPath(path, stroke)
                line(c, 11.5f, 9.5f, 16.5f, 14.5f)
                line(c, 16.5f, 9.5f, 11.5f, 14.5f)
            }
            Kind.CHART -> {
                line(c, 4f, 20f, 20f, 20f)
                line(c, 7f, 16f, 7f, 12f)
                line(c, 12f, 16f, 12f, 6f)
                line(c, 17f, 16f, 17f, 9f)
            }
        }
        c.restore()
    }

    private fun shield(): Path = path.apply {
        reset()
        moveTo(12f, 2.5f)
        lineTo(19.5f, 5.5f)
        lineTo(19.5f, 11f)
        cubicTo(19.5f, 15.8f, 16.3f, 19.6f, 12f, 21.5f)
        cubicTo(7.7f, 19.6f, 4.5f, 15.8f, 4.5f, 11f)
        lineTo(4.5f, 5.5f)
        close()
    }

    private fun line(c: Canvas, vararg p: Float) {
        path.reset()
        path.moveTo(p[0], p[1])
        var i = 2
        while (i + 1 < p.size) {
            path.lineTo(p[i], p[i + 1])
            i += 2
        }
        c.drawPath(path, stroke)
    }

    private fun rr(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float) {
        oval.set(l, t, r, b)
        c.drawRoundRect(oval, rad, rad, stroke)
    }

    override fun setAlpha(alpha: Int) {
        stroke.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        stroke.colorFilter = colorFilter
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Cincin sisa waktu. */
class RingView(ctx: Context) : View(ctx) {
    var fraction = 1f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    var ringColor = Palette.LIME
        set(v) { field = v; invalidate() }
    var trackColor = 0x1A111113
        set(v) { field = v; invalidate() }
    var strokePx = ctx.dpf(12f)

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val r = RectF()

    override fun onDraw(c: Canvas) {
        val half = strokePx / 2f
        r.set(half, half, width - half, height - half)
        p.strokeWidth = strokePx
        p.color = trackColor
        c.drawOval(r, p)
        if (fraction > 0f) {
            p.color = ringColor
            c.drawArc(r, -90f, 360f * fraction, false, p)
        }
    }
}

/** Progres bersegmen (mis. 4 dari 7 langkah). */
class SegmentsView(ctx: Context) : View(ctx) {
    var total = 7
        set(v) { field = v; invalidate() }
    var done = 0
        set(v) { field = v; invalidate() }
    var doneColor = Palette.INK
    var todoColor = Palette.SUNKEN

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    override fun onDraw(c: Canvas) {
        if (total <= 0) return
        val gap = context.dpf(6f)
        val w = (width - gap * (total - 1)) / total
        val h = height.toFloat()
        for (i in 0 until total) {
            val left = i * (w + gap)
            r.set(left, 0f, left + w, h)
            p.color = if (i < done) doneColor else todoColor
            c.drawRoundRect(r, h / 2f, h / 2f, p)
        }
    }
}

/** Titik-titik PIN. */
class DotsView(ctx: Context, private val onDark: Boolean) : View(ctx) {
    var count = 4
        set(v) { field = v; requestLayout(); invalidate() }
    var filled = 0
        set(v) { field = v; invalidate() }
    var error = false
        set(v) { field = v; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = ctx.dpf(14f)
    private val gap = ctx.dpf(16f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (count * dot + (count - 1) * gap + 4).toInt()
        setMeasuredDimension(w, (dot + 4).toInt())
    }

    override fun onDraw(c: Canvas) {
        val base = if (onDark) Palette.WHITE else Palette.INK
        val ok = if (error) Palette.CORAL else base
        for (i in 0 until count) {
            val cx = 2 + dot / 2 + i * (dot + gap)
            val cy = height / 2f
            if (i < filled) {
                p.style = Paint.Style.FILL
                p.color = ok
                c.drawCircle(cx, cy, dot / 2, p)
            } else {
                p.style = Paint.Style.STROKE
                p.strokeWidth = context.dpf(1.8f)
                p.color = if (error) Palette.CORAL else (if (onDark) 0x66FFFFFF else 0x55111113)
                c.drawCircle(cx, cy, dot / 2 - context.dpf(1f), p)
            }
        }
    }
}
