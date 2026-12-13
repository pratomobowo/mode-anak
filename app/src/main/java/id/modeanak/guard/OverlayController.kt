package id.modeanak.guard

import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import id.modeanak.R
import id.modeanak.ui.Glyph
import id.modeanak.ui.Palette
import id.modeanak.ui.W
import id.modeanak.ui.dp
import id.modeanak.ui.dpf
import id.modeanak.ui.rounded
import id.modeanak.ui.text

/**
 * Menampilkan layar di atas aplikasi lain lewat jendela aksesibilitas
 * (tidak perlu izin "tampil di atas aplikasi lain").
 */
class OverlayController(private val guard: GuardService) {
    private val ctx = ContextThemeWrapper(guard, R.style.AppTheme)
    private val wm = guard.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private var block: BlockScreen? = null
    private var blockedPkg: String? = null
    private var timeUp: TimeUpScreen? = null
    private var banner: View? = null
    private val hideBannerTask = Runnable { hideBanner() }

    private fun fullScreenParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.OPAQUE,
    ).apply {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (Build.VERSION.SDK_INT >= 30) fitInsetsTypes = 0
    }

    /** true kalau ini percobaan baru (untuk dihitung di riwayat). */
    fun showBlock(pkg: String, label: String): Boolean {
        if (timeUp != null) return false
        if (blockedPkg == pkg && block != null) return false
        val existing = block
        if (existing != null) {
            existing.setTarget(pkg, label)
            blockedPkg = pkg
            return true
        }
        val v = BlockScreen(ctx, guard)
        v.setTarget(pkg, label)
        if (!add(v, fullScreenParams())) return false
        block = v
        blockedPkg = pkg
        return true
    }

    fun hideBlock() {
        block?.let { remove(it) }
        block = null
        blockedPkg = null
    }

    fun showTimeUp() {
        if (timeUp != null) return
        hideBlock()
        val v = TimeUpScreen(ctx, guard)
        if (add(v, fullScreenParams())) timeUp = v
    }

    fun hideTimeUp() {
        timeUp?.let { remove(it) }
        timeUp = null
    }

    fun showBanner(text: String, durationMs: Long = 4500L) {
        hideBanner()
        val tv: TextView = ctx.text(text, 16f, Palette.WHITE, W.SEMI).apply {
            background = rounded(Palette.INK, ctx.dpf(999f))
            setPadding(ctx.dp(22), ctx.dp(14), ctx.dp(26), ctx.dp(14))
            gravity = Gravity.CENTER_VERTICAL
            setCompoundDrawablesRelative(Glyph(Glyph.Kind.CLOCK, Palette.LIME, ctx.dpf(2f), ctx.dp(20)), null, null, null)
            compoundDrawablePadding = ctx.dp(10)
            elevation = ctx.dpf(8f)
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = ctx.dp(56)
        }
        if (add(tv, lp)) {
            banner = tv
            handler.postDelayed(hideBannerTask, durationMs)
        }
    }

    private fun hideBanner() {
        handler.removeCallbacks(hideBannerTask)
        banner?.let { remove(it) }
        banner = null
    }

    fun hideAll() {
        hideBlock()
        hideTimeUp()
        hideBanner()
    }

    private fun add(v: View, lp: WindowManager.LayoutParams): Boolean = try {
        wm.addView(v, lp)
        true
    } catch (e: Exception) {
        false
    }

    private fun remove(v: View) {
        try { wm.removeView(v) } catch (e: Exception) { }
    }
}
