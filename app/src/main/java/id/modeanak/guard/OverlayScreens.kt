package id.modeanak.guard

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import id.modeanak.core.PinManager
import id.modeanak.core.Prefs
import id.modeanak.ui.BtnStyle
import id.modeanak.ui.Palette
import id.modeanak.ui.PinPadView
import id.modeanak.ui.button
import id.modeanak.ui.dp
import id.modeanak.ui.hbox
import id.modeanak.ui.label
import id.modeanak.ui.matchWrap
import id.modeanak.ui.vbox
import id.modeanak.ui.wrap

/** Kerangka layar penuh gelap dengan isi di tengah yang bisa diganti. */
abstract class FullScreen(ctx: Context) : FrameLayout(ctx) {
    protected val content: LinearLayout = ctx.vbox(14).apply { gravity = Gravity.CENTER_HORIZONTAL }

    init {
        setBackgroundColor(Palette.DARK_BG)
        isClickable = true // tahan semua sentuhan supaya tidak tembus ke aplikasi di belakang
        val scroll = ScrollView(ctx).apply {
            isFillViewport = true
            val holder = FrameLayout(ctx)
            holder.addView(
                content,
                LayoutParams(ctx.dp(520).coerceAtMost(resources.displayMetrics.widthPixels - ctx.dp(32)), LayoutParams.WRAP_CONTENT, Gravity.CENTER),
            )
            addView(holder, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val pad = ctx.dp(24)
        setPadding(pad, pad * 2, pad, pad)
    }

    protected fun big(emoji: String) = context.label(emoji, 64f, Color.WHITE).apply { gravity = Gravity.CENTER }
    protected fun title(t: String) = context.label(t, 26f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }
    protected fun body(t: String) = context.label(t, 17f, 0xCCFFFFFF.toInt()).apply { gravity = Gravity.CENTER }

    protected fun addCentered(v: View) = content.addView(v, matchWrap())

    protected fun pinPad(title: String, onOk: () -> Unit, onCancel: () -> Unit) {
        content.removeAllViews()
        val pad = PinPadView(context, onDark = true, autoSubmitLength = Prefs(context).pinLength) { p, pin ->
            val err = PinManager(context).verifyMessage(pin)
            if (err == null) onOk() else p.showError(err)
        }
        pad.setTitle(title)
        addCentered(pad)
        addCentered(context.button("Batal", BtnStyle.ON_DARK) { onCancel() })
    }
}

/** Layar saat anak membuka aplikasi yang belum diizinkan. */
class BlockScreen(ctx: Context, private val guard: GuardService) : FullScreen(ctx) {
    private var pkg = ""
    private var appLabel = ""

    fun setTarget(pkg: String, label: String) {
        this.pkg = pkg
        this.appLabel = label
        showMessage()
    }

    private fun showMessage() {
        content.removeAllViews()
        addCentered(big("🔒"))
        addCentered(title("Belum diizinkan"))
        addCentered(body("\"$appLabel\" belum ada di daftar aplikasi anak.\nMinta izin ke orang tua dulu ya."))
        val row = context.hbox(12).apply { gravity = Gravity.CENTER }
        row.addView(context.button("↩ Kembali", BtnStyle.ON_DARK) { guard.blockBack() }, wrap())
        row.addView(context.button("🏠 Beranda", BtnStyle.PRIMARY) { guard.blockHome() }, wrap())
        addCentered(row)
        addCentered(
            context.button("Orang tua: izinkan sementara", BtnStyle.ON_DARK) {
                pinPad(
                    "PIN orang tua untuk mengizinkan \"$appLabel\" sampai sesi selesai",
                    onOk = { guard.tempAllow(pkg) },
                    onCancel = { showMessage() },
                )
            }.apply { alpha = 0.8f },
        )
    }
}

/** Layar saat waktu sesi habis. Hanya bisa ditutup dengan PIN orang tua. */
class TimeUpScreen(ctx: Context, private val guard: GuardService) : FullScreen(ctx) {
    init { showMessage() }

    private fun showMessage() {
        content.removeAllViews()
        addCentered(big("⏰"))
        addCentered(title("Waktu main sudah habis"))
        addCentered(body("Hebat, sudah main dengan baik!\nSekarang kembalikan tablet ke orang tua ya 😊"))
        addCentered(context.button("Orang tua", BtnStyle.ON_DARK) { askPin() })
    }

    private fun askPin() {
        pinPad("PIN orang tua", onOk = { showOptions() }, onCancel = { showMessage() })
    }

    private fun showOptions() {
        content.removeAllViews()
        addCentered(title("Pilihan orang tua"))
        val row = context.hbox(12).apply { gravity = Gravity.CENTER }
        row.addView(context.button("+15 menit", BtnStyle.PRIMARY) { guard.extendSession(15) }, wrap())
        row.addView(context.button("+30 menit", BtnStyle.PRIMARY) { guard.extendSession(30) }, wrap())
        addCentered(row)
        addCentered(context.button("Akhiri sesi", BtnStyle.ON_DARK) { guard.endSession() })
        addCentered(context.button("Batal", BtnStyle.ON_DARK) { showMessage() }.apply { alpha = 0.7f })
    }
}
