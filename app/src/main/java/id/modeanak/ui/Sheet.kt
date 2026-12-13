package id.modeanak.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * Dialog bergaya kartu (pengganti AlertDialog bawaan).
 * Dibangun dengan Context Activity; [previewCard] dipakai pratinjau tanpa membuka dialog.
 */
class Sheet(private val activity: Context) {
    private var dialog: Dialog? = null
    val body: LinearLayout = sheetCard(activity)
    private val actions = activity.vbox(10)
    private var hasActions = false
    private var assembled = false
    private var isCancelable = true

    fun icon(kind: Glyph.Kind, bg: Int = Palette.LIME, fg: Int = Palette.INK): Sheet = apply {
        body.addView(activity.badge(kind, bg, fg, 52, 24))
    }

    fun eyebrow(t: String): Sheet = apply { body.addView(activity.eyebrow(t)) }

    fun title(t: String): Sheet = apply { body.addView(activity.display(t, 26f), matchWrap()) }

    fun message(t: CharSequence): Sheet = apply { body.addView(activity.body(t, 15f), matchWrap()) }

    fun content(v: View): Sheet = apply { body.addView(v, matchWrap()) }

    /** Catatan kecil berlatar lembut, mis. untuk tips atau pengecualian. */
    fun note(t: CharSequence): Sheet = apply {
        val box = activity.hbox(10).apply {
            gravity = Gravity.TOP
            background = rounded(Palette.SUNKEN, activity.dpf(16f))
            setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12))
        }
        box.addView(activity.badge(Glyph.Kind.SPARK, Palette.LIME, Palette.INK, 26, 13))
        box.addView(activity.body(t, 13.5f, Palette.INK), weighted())
        body.addView(box, matchWrap())
    }

    fun action(label: String, style: Btn = Btn.INK, dismiss: Boolean = true, onClick: () -> Unit = {}): Sheet = apply {
        hasActions = true
        actions.addView(
            activity.pill(label, style) {
                if (dismiss) dialog?.dismiss()
                onClick()
            },
            matchWrap(),
        )
    }

    fun cancelable(b: Boolean): Sheet = apply {
        isCancelable = b
        dialog?.setCancelable(b)
        dialog?.setCanceledOnTouchOutside(b)
    }

    fun dismiss() {
        dialog?.dismiss()
    }

    val isShowing: Boolean get() = dialog?.isShowing == true

    private fun assemble(): LinearLayout {
        if (!assembled) {
            assembled = true
            if (hasActions) body.addView(actions, matchWrap().apply { topMargin = activity.dp(6) })
        }
        return body
    }

    /** Kartu sheet apa adanya, tanpa dialog (untuk pratinjau). */
    fun previewCard(): View = assemble()

    fun show(): Sheet = apply {
        val d = Dialog(activity)
        dialog = d
        d.setCancelable(isCancelable)
        d.setCanceledOnTouchOutside(isCancelable)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val scroll = ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            addView(assemble())
        }
        d.setContentView(scroll)
        d.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val maxW = activity.dp(520)
            val screenW = activity.resources.displayMetrics.widthPixels
            w.setLayout(minOf(maxW, screenW - activity.dp(32)), ViewGroup.LayoutParams.WRAP_CONTENT)
            w.setGravity(Gravity.CENTER)
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.55f)
        }
        d.show()
    }

    companion object {
        fun sheetCard(ctx: Context): LinearLayout = ctx.vbox(14).apply {
            background = rounded(Palette.SURFACE, ctx.dpf(32f))
            setPadding(ctx.dp(28), ctx.dp(28), ctx.dp(28), ctx.dp(24))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        /** Konfirmasi singkat dua tombol. */
        fun confirm(
            activity: Activity,
            icon: Glyph.Kind,
            title: String,
            message: String,
            yes: String,
            yesStyle: Btn = Btn.INK,
            no: String = "Batal",
            onYes: () -> Unit,
        ) {
            Sheet(activity).icon(icon).title(title).message(message)
                .action(yes, yesStyle) { onYes() }
                .action(no, Btn.TEXT)
                .show()
        }
    }
}

/** Baris langkah bernomor di dalam sheet. */
fun Context.numberedSteps(steps: List<String>): View {
    val box = vbox(12)
    steps.forEachIndexed { i, s ->
        val row = hbox(12).apply { gravity = Gravity.TOP }
        row.addView(
            text("${i + 1}", 13f, Palette.INK, W.BOLD).apply {
                gravity = Gravity.CENTER
                background = oval(Palette.LIME)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            },
        )
        row.addView(body(s, 14.5f, Palette.INK), weighted())
        box.addView(row, matchWrap())
    }
    return box
}
