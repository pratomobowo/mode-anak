package id.modeanak.ui

import android.app.Activity
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import id.modeanak.core.PinHasher
import id.modeanak.core.PinManager
import id.modeanak.core.Prefs

/** Dialog PIN untuk layar-layar orang tua. */
object PinGate {

    private fun centered(activity: Activity, pad: PinPadView): FrameLayout = FrameLayout(activity).apply {
        addView(pad, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
    }

    fun ask(activity: Activity, title: String = "Masukkan PIN orang tua", onOk: () -> Unit) {
        lateinit var sheet: Sheet
        val pad = PinPadView(activity, onDark = false, autoSubmitLength = Prefs(activity).pinLength) { p, pin ->
            val err = PinManager(activity).verifyMessage(pin)
            if (err == null) {
                sheet.dismiss()
                onOk()
            } else {
                p.showError(err)
            }
        }
        pad.setTitle(title)
        sheet = Sheet(activity).content(centered(activity, pad)).action("Batal", Btn.TEXT).show()
    }

    /** Buat PIN baru: ketik, lalu ulangi. */
    fun create(activity: Activity, cancelable: Boolean, onDone: () -> Unit): Sheet {
        lateinit var sheet: Sheet
        var first: String? = null
        val pad = PinPadView(activity, onDark = false, autoSubmitLength = 0) { p, pin ->
            val f = first
            when {
                !PinHasher.isValidPin(pin) -> p.showError("PIN harus 4–6 angka")
                f == null -> {
                    first = pin
                    p.setTitle("Ulangi PIN yang sama")
                    p.clear()
                }
                f != pin -> {
                    first = null
                    p.setTitle("Buat PIN orang tua")
                    p.showError("PIN tidak sama, ulangi dari awal")
                }
                else -> {
                    PinManager(activity).setPin(pin)
                    sheet.dismiss()
                    Toast.makeText(activity, "PIN tersimpan. Jangan beri tahu anak ya!", Toast.LENGTH_LONG).show()
                    onDone()
                }
            }
        }
        pad.setTitle("Buat PIN orang tua")
        sheet = Sheet(activity)
            .eyebrow("Langkah pertama")
            .message("PIN 4–6 angka ini dipakai untuk membuka kunci, menambah waktu, dan mengubah pengaturan. Tekan ✓ setelah selesai.")
            .content(centered(activity, pad))
            .cancelable(cancelable)
        if (cancelable) sheet.action("Batal", Btn.TEXT)
        sheet.show()
        return sheet
    }
}
