package id.modeanak.ui

import android.app.Activity
import android.app.AlertDialog
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import id.modeanak.core.PinHasher
import id.modeanak.core.PinManager
import id.modeanak.core.Prefs

/** Dialog PIN untuk layar-layar orang tua. */
object PinGate {

    private fun wrapPad(activity: Activity, pad: PinPadView): FrameLayout =
        FrameLayout(activity).apply {
            setPadding(activity.dp(16), activity.dp(20), activity.dp(16), activity.dp(4))
            addView(
                pad,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL),
            )
        }

    fun ask(activity: Activity, title: String = "Masukkan PIN orang tua", onOk: () -> Unit) {
        lateinit var dialog: AlertDialog
        val pad = PinPadView(activity, onDark = false, autoSubmitLength = Prefs(activity).pinLength) { p, pin ->
            val err = PinManager(activity).verifyMessage(pin)
            if (err == null) {
                dialog.dismiss()
                onOk()
            } else {
                p.showError(err)
            }
        }
        pad.setTitle(title)
        dialog = AlertDialog.Builder(activity)
            .setView(wrapPad(activity, pad))
            .setNegativeButton("Batal", null)
            .create()
        dialog.show()
    }

    /** Buat PIN baru: ketik, lalu ulangi. */
    fun create(activity: Activity, cancelable: Boolean, onDone: () -> Unit): AlertDialog {
        lateinit var dialog: AlertDialog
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
                    p.setTitle("Buat PIN orang tua (4–6 angka)")
                    p.showError("PIN tidak sama, ulangi dari awal")
                }
                else -> {
                    PinManager(activity).setPin(pin)
                    dialog.dismiss()
                    Toast.makeText(activity, "PIN tersimpan. Jangan beri tahu anak ya!", Toast.LENGTH_LONG).show()
                    onDone()
                }
            }
        }
        pad.setTitle("Buat PIN orang tua (4–6 angka)")
        val builder = AlertDialog.Builder(activity)
            .setView(wrapPad(activity, pad))
            .setCancelable(cancelable)
        if (cancelable) builder.setNegativeButton("Batal", null)
        dialog = builder.create()
        dialog.setCanceledOnTouchOutside(cancelable)
        dialog.show()
        return dialog
    }
}
