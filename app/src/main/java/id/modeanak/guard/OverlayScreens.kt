package id.modeanak.guard

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import id.modeanak.core.PinManager
import id.modeanak.core.SessionLimits
import id.modeanak.core.Prefs
import id.modeanak.ui.Btn
import id.modeanak.ui.DurationPadView
import id.modeanak.ui.Glyph
import id.modeanak.ui.PinPadView
import id.modeanak.ui.darkFrame
import id.modeanak.ui.deviceNoun
import id.modeanak.ui.display
import id.modeanak.ui.eyebrow
import id.modeanak.ui.hbox
import id.modeanak.ui.lockContent
import id.modeanak.ui.matchWrap
import id.modeanak.ui.pill
import id.modeanak.ui.vbox
import id.modeanak.ui.wrap
import id.modeanak.ui.Palette

/** Callback dari layar overlay ke penjaga (dipisah supaya layar bisa dipratinjau tanpa layanan). */
interface OverlayActions {
    fun blockBack()
    fun blockHome()
    fun tempAllow(pkg: String)
    fun extendSession(minutes: Int)
    fun endSession()
}

/** Kerangka layar penuh gelap yang isinya bisa diganti. */
abstract class FullScreen(ctx: Context) : FrameLayout(ctx) {
    private val slot = FrameLayout(ctx)

    init {
        addView(darkFrame(ctx, slot), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    protected fun show(v: View) {
        slot.removeAllViews()
        slot.addView(v, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    protected fun pinPad(title: String, onOk: () -> Unit, onCancel: () -> Unit) {
        val box = context.vbox(16).apply { gravity = Gravity.CENTER_HORIZONTAL }
        val pad = PinPadView(context, onDark = true, autoSubmitLength = Prefs(context).pinLength) { p, pin ->
            val err = PinManager(context).verifyMessage(pin)
            if (err == null) onOk() else p.showError(err)
        }
        pad.setTitle(title)
        box.addView(pad, wrap().apply { gravity = Gravity.CENTER_HORIZONTAL })
        box.addView(context.pill("Batal", Btn.TEXT_ON_DARK) { onCancel() }, wrap().apply { gravity = Gravity.CENTER_HORIZONTAL })
        show(box)
    }

    protected fun buttonRow(vararg buttons: View): LinearLayout {
        val row = context.hbox(12).apply { gravity = Gravity.CENTER }
        buttons.forEach { row.addView(it, wrap()) }
        return row
    }
}

/** Layar saat anak membuka aplikasi yang belum diizinkan. */
class BlockScreen(ctx: Context, private val actions: OverlayActions) : FullScreen(ctx) {
    private var pkg = ""
    private var appLabel = ""

    fun setTarget(pkg: String, label: String) {
        this.pkg = pkg
        this.appLabel = label
        showMessage()
    }

    private fun showMessage() {
        val c = context.lockContent(
            Glyph.Kind.LOCK, "Akses dibatasi", "Belum diizinkan.",
            "“$appLabel” perlu izin orang tua. Minta dulu, ya.",
        )
        c.addView(
            buttonRow(
                context.pill("Ke beranda", Btn.LIME, icon = Glyph.Kind.HOME, heightDp = 60, textSize = 17f) { actions.blockHome() },
                context.pill("Kembali", Btn.ON_DARK, icon = Glyph.Kind.BACK, heightDp = 60, textSize = 17f) { actions.blockBack() },
            ),
            matchWrap(),
        )
        c.addView(
            context.pill("Orang tua? Izinkan sementara", Btn.TEXT_ON_DARK, icon = Glyph.Kind.USER, textSize = 14f) {
                pinPad(
                    "PIN untuk mengizinkan “$appLabel” sampai sesi selesai",
                    onOk = { actions.tempAllow(pkg) },
                    onCancel = { showMessage() },
                )
            },
            wrap().apply { gravity = Gravity.CENTER_HORIZONTAL },
        )
        show(c)
    }
}

/** Layar saat waktu sesi habis. Hanya bisa ditutup dengan PIN orang tua. */
class TimeUpScreen(ctx: Context, private val actions: OverlayActions) : FullScreen(ctx) {
    init { showMessage() }

    private fun showMessage() {
        val c = context.lockContent(
            Glyph.Kind.CLOCK, "Sesi selesai", "Waktunya istirahat.",
            "Hebat, kamu sudah main dengan baik! Sekarang kembalikan ${context.deviceNoun} ke orang tua, ya.",
        )
        c.addView(
            context.pill("Orang tua", Btn.LIME, icon = Glyph.Kind.LOCK, heightDp = 60, textSize = 17f) {
                pinPad("PIN orang tua", onOk = { showOptions() }, onCancel = { showMessage() })
            },
            wrap().apply { gravity = Gravity.CENTER_HORIZONTAL },
        )
        show(c)
    }

    private fun showOptions() {
        val c = context.vbox(18).apply { gravity = Gravity.CENTER_HORIZONTAL }
        c.addView(context.eyebrow("Pilihan orang tua", Palette.LIME).apply { gravity = Gravity.CENTER }, matchWrap())
        c.addView(context.display("Tambah waktu?", 56f, Palette.WHITE).apply { gravity = Gravity.CENTER }, matchWrap())
        c.addView(
            buttonRow(
                context.pill("+15 menit", Btn.LIME, heightDp = 64, textSize = 18f) { actions.extendSession(15) },
                context.pill("+30 menit", Btn.LIME, heightDp = 64, textSize = 18f) { actions.extendSession(30) },
            ),
            matchWrap().apply { topMargin = context.resources.displayMetrics.density.let { (8 * it).toInt() } },
        )
        c.addView(
            buttonRow(
                context.pill("Waktu lain", Btn.ON_DARK, icon = Glyph.Kind.EDIT, heightDp = 60, textSize = 17f) { showCustom() },
                context.pill("Akhiri sesi", Btn.ON_DARK, heightDp = 60, textSize = 17f) { actions.endSession() },
            ),
            matchWrap(),
        )
        c.addView(context.pill("Batal", Btn.TEXT_ON_DARK) { showMessage() }, wrap().apply { gravity = Gravity.CENTER_HORIZONTAL })
        show(c)
    }

    /** Orang tua mengetik sendiri lama tambahan waktunya. */
    internal fun showCustom() {
        val c = context.vbox(14).apply { gravity = Gravity.CENTER_HORIZONTAL }
        c.addView(context.eyebrow("Tambah waktu", Palette.LIME).apply { gravity = Gravity.CENTER }, matchWrap())
        c.addView(context.display("Berapa lama?", 44f, Palette.WHITE).apply { gravity = Gravity.CENTER }, matchWrap())
        c.addView(
            DurationPadView(context, onDark = true, SessionLimits.MIN_MINUTES, SessionLimits.MAX_EXTEND_MINUTES) { actions.extendSession(it) },
            matchWrap(),
        )
        c.addView(context.pill("Kembali", Btn.TEXT_ON_DARK) { showOptions() }, wrap().apply { gravity = Gravity.CENTER_HORIZONTAL })
        show(c)
    }
}
