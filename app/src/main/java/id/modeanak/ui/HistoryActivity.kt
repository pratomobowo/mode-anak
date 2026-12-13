package id.modeanak.ui

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import id.modeanak.core.AppCatalog
import id.modeanak.core.HistoryStore
import id.modeanak.core.TimeText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Riwayat sesi anak di tablet ini. */
class HistoryActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        val col = scrollPage()
        col.addView(pageHeader("Riwayat sesi", "Disimpan hanya di tablet ini (100 sesi terakhir)."))
        val items = HistoryStore(this).all()
        if (items.isEmpty()) {
            col.addView(label("Belum ada sesi.", 16f, Palette.MUTED))
            return
        }
        val fmt = SimpleDateFormat("EEEE, d MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"))
        for (e in items) {
            val c = card(4)
            c.addView(label(fmt.format(Date(e.startedAt)), 16f, bold = true))
            val actualMin = ((e.endedAt - e.startedAt) / 60_000L).toInt()
            val plan = TimeText.minutesLabel(e.plannedMinutes) +
                if (e.extendedMinutes > 0) " + ${TimeText.minutesLabel(e.extendedMinutes)}" else ""
            c.addView(label("Durasi: ${TimeText.minutesLabel(actualMin)} (rencana $plan)", 14f, Palette.MUTED))
            c.addView(label("Akses yang diblokir: ${e.blockedCount}", 14f, if (e.blockedCount > 0) Palette.WARN else Palette.MUTED))
            if (e.apps.isNotEmpty()) {
                val names = e.apps.map { AppCatalog.label(this, it) }.sorted().joinToString(", ")
                c.addView(label("Dibuka: $names", 14f, Palette.MUTED))
            }
            col.addView(c, matchWrap())
        }
        col.addView(
            button("Hapus riwayat", BtnStyle.DANGER) {
                AlertDialog.Builder(this)
                    .setTitle("Hapus semua riwayat?")
                    .setPositiveButton("Hapus") { _, _ ->
                        HistoryStore(this).clear()
                        window.decorView.postDelayed({ render() }, 200)
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            },
            matchWrap(),
        )
    }
}
